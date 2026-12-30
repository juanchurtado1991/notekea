package app.notekea.feature.clips.presentation

import app.notekea.core.common.AppDispatchers
import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.time.CalendarDate
import app.notekea.core.common.time.LocalCalendar
import app.notekea.core.notes.domain.files.WebSourcesFolder
import app.notekea.core.ui.mvi.BaseViewModel
import app.notekea.core.web.domain.PageBrowser
import app.notekea.feature.clips.domain.clip.ClipStep
import app.notekea.feature.clips.domain.clip.ClipWebPageUseCase
import app.notekea.feature.clips.domain.clip.WebClip
import app.notekea.feature.clips.domain.clip.WebClipWriter
import app.notekea.feature.clips.domain.section.ClipSectionUseCase
import app.notekea.feature.clips.domain.section.DescribeSectionUseCase
import app.notekea.feature.clips.domain.section.FindSectionUseCase
import app.notekea.feature.clips.domain.section.SectionLinks
import app.notekea.feature.clips.domain.section.SectionStep
import app.notekea.feature.clips.domain.update.AutomaticWebUpdate
import app.notekea.feature.clips.domain.update.UpdateStep
import app.notekea.feature.clips.domain.update.UpdateWebSourcesUseCase
import kotlin.time.Clock
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext

/** Pages can weigh megabytes, so they are read on the default dispatcher. */
class ClipViewModel(
    private val vaultPath: String,
    private val clipWebPage: ClipWebPageUseCase,
    private val findSection: FindSectionUseCase,
    private val clipSection: ClipSectionUseCase,
    private val describeSection: DescribeSectionUseCase,
    private val updateWebSources: UpdateWebSourcesUseCase,
    private val webClipWriter: WebClipWriter,
    private val localCalendar: LocalCalendar,
    private val clock: Clock,
    private val automatic: AutomaticWebUpdate,
    private val pageBrowser: PageBrowser,
    private val dispatchers: AppDispatchers
) : BaseViewModel<ClipState, ClipIntent, ClipEffect>(ClipState()) {
    private var clipping: Job? = null

    init {
        launchGuarded(::logError) { showLastUpdate() }

        launchGuarded(::logError) {
            automatic.turns(vaultPath = vaultPath).collect {
                onIntent(ClipIntent.OnUpdate(WebSourcesFolder.PATH, false))
            }
        }
    }

    private var updating: Job? = null

    override fun handleIntent(intent: ClipIntent) {
        when (intent) {
            ClipIntent.OnOpen -> {
                reduceDialog { ClipDialogState(true) }
            }

            is ClipIntent.OnUrlChange -> {
                changeUrl(intent.url)
            }

            ClipIntent.OnClip -> {
                ask()
            }

            ClipIntent.OnClipPage -> {
                clipPage()
            }

            ClipIntent.OnClipSection -> {
                state.value.dialog.section
                    ?.let { clipWhole(it) }
            }

            ClipIntent.OnClipAll -> {
                state.value.dialog.section
                    ?.let { clipWhole(it.everyPage()) }
            }

            is ClipIntent.OnClipDeep -> {
                clipDeep(intent.levels)
            }

            is ClipIntent.OnUpdate -> {
                update(intent.path, intent.isShown)
            }

            ClipIntent.OnUpdateShow -> {
                reduceUpdate { it.copy(isShown = true) }
            }

            ClipIntent.OnUpdateDismiss -> {
                updating?.cancel()
                reduceUpdate { it.copy(step = null, isShown = false) }
            }

            ClipIntent.OnDismiss -> {
                clipping?.cancel()
                reduceDialog { ClipDialogState() }
            }
        }
    }

    private fun reduceDialog(change: (ClipDialogState) -> ClipDialogState) = reduce {
        it.copy(dialog = change(it.dialog))
    }

    private fun reduceUpdate(change: (ClipUpdateState) -> ClipUpdateState) = reduce {
        it.copy(update = change(it.update))
    }

    // The URL must not change during a clip: every step reads it.
    private fun changeUrl(url: String) = reduceDialog {
        if (it.isBusy) it else it.copy(url = url, error = null, hasWriteFailed = false, section = null)
    }

    private val url: String get() = state.value.dialog.url
        .trim()

    private fun ask() {
        if (!state.value.dialog.canClip) return

        clipping = launchReading(::logError) {
            reduceDialog { it.copy(step = ClipStep.Fetching, error = null, hasWriteFailed = false) }

            when (val found = withContext(dispatchers.default) { findSection(url) }) {
                is Outcome.Failure -> {
                    reduceDialog { it.copy(step = null, error = found.error) }
                }

                is Outcome.Success -> {
                    val links = found.value

                    if (links.urls.isEmpty()) {
                        clipPage()
                    } else {
                        val summary = describeSection(links)
                        reduceDialog { it.copy(step = null, section = links, sectionSummary = summary) }
                    }
                }
            }
        }
    }

    private fun clipPage() {
        reduceDialog { it.copy(section = null) }

        clipping = launchReading(::logError) {
            clipWebPage(url = url).flowOn(dispatchers.default).collect { step ->
                reduceDialog {
                    it.copy(step = step, error = (step as? ClipStep.Failed)?.error)
                }

                if (step is ClipStep.Done) written(step.clip)
            }
        }
    }

    private fun clipDeep(levels: Int) {
        clipping = launchReading(::logError) {
            reduceDialog { it.copy(step = ClipStep.Fetching, section = null) }

            val found = withContext(dispatchers.default) { findSection(url, levels) }

            reduceDialog { it.copy(step = null) }

            when (found) {
                is Outcome.Success -> clipWhole(found.value, levels)
                is Outcome.Failure -> reduceDialog { it.copy(error = found.error) }
            }
        }
    }

    private fun update(path: RelativePath, isShown: Boolean) {
        if (updating?.isActive == true) {
            if (isShown) reduceUpdate { it.copy(isShown = true) }
            return
        }

        reduceUpdate { it.copy(step = null, isShown = isShown, hasFailed = false) }

        updating = launchReading(::updateFailed) {
            updateWebSources(
                vaultPath = vaultPath,
                target = path,
                today = CalendarDate.today(localCalendar, clock).iso,
                onRewritten = { emit(ClipEffect.Rewritten(it)) }
            ).flowOn(dispatchers.default).collect { step ->
                reduceUpdate { it.copy(step = step) }
                if (step is UpdateStep.Done) finished(step, path)
            }

            if (!state.value.update.isShown) reduceUpdate { it.copy(step = null) }
        }
    }

    // The next automatic turn counts only from a run over every source that read a page, so offline retries.
    private suspend fun finished(done: UpdateStep.Done, target: RelativePath) {
        val isEverySource = WebSourcesFolder.isItself(target)
        if (isEverySource && (done.read > 0 || done.failed == 0)) automatic.done(vaultPath)
        reduceUpdate { it.copy(hasFailed = done.read == 0 && done.failed > 0) }
        showLastUpdate()
    }

    private suspend fun showLastUpdate() {
        val days = automatic.daysSinceLast(vaultPath)
        reduceUpdate { it.copy(daysSinceLast = days) }
    }

    private fun clipWhole(links: SectionLinks, levels: Int = 1) {
        clipping = launchReading(::logError) {
            clipSection(url = url, links = links).flowOn(dispatchers.default).collect { step ->
                when (step) {
                    is SectionStep.Clipping -> {
                        reduceDialog { it.copy(progress = step, section = null) }
                    }

                    is SectionStep.Failed -> {
                        reduceDialog { it.copy(progress = null, error = step.error) }
                    }

                    is SectionStep.Done -> {
                        val summary = state.value.dialog.sectionSummary

                        written(step.copy(summary = summary), levels)
                    }
                }
            }
        }
    }

    private suspend fun written(clip: WebClip) {
        val path = webClipWriter.page(vaultPath, clip, CalendarDate.today(localCalendar, clock).iso)
        opened(path)
    }

    private suspend fun written(done: SectionStep.Done, levels: Int) {
        val path = webClipWriter.section(
            vaultPath,
            done,
            CalendarDate.today(localCalendar, clock).iso,
            levels
        )

        opened(path)
    }

    // A clip cancelled while its notes were written has them all, and opens none.
    private suspend fun opened(path: RelativePath?) {
        currentCoroutineContext().ensureActive()

        if (path == null) {
            return reduceDialog { it.copy(step = null, progress = null, hasWriteFailed = true) }
        }

        reduceDialog { ClipDialogState() }
        emit(ClipEffect.Opened(path))
    }

    private fun launchReading(onError: (Throwable) -> Unit, block: suspend () -> Unit): Job =
        launchGuarded(onError) { pageBrowser.kept(block) }

    private fun logError(throwable: Throwable) {
        logger.w(throwable) { FAILED_MESSAGE }
        reduceDialog { it.copy(step = null, progress = null) }
    }

    // A throwing update must end as failed, or the dialog and status bar stay stuck.
    private fun updateFailed(throwable: Throwable) {
        logger.w(throwable) { UPDATE_FAILED_MESSAGE }
        reduceUpdate { it.copy(step = null, hasFailed = true) }
    }

    private companion object {
        const val FAILED_MESSAGE = "The page could not be clipped"
        const val UPDATE_FAILED_MESSAGE = "The web sources could not be updated"
    }
}
