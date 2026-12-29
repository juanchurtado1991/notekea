package app.notekea.clips.presentation

import app.notekea.clips.domain.AutomaticWebUpdate
import app.notekea.clips.domain.ClipSectionUseCase
import app.notekea.clips.domain.ClipStep
import app.notekea.clips.domain.ClipWebPageUseCase
import app.notekea.clips.domain.DescribeSectionUseCase
import app.notekea.clips.domain.FindSectionUseCase
import app.notekea.clips.domain.SectionLinks
import app.notekea.clips.domain.SectionStep
import app.notekea.clips.domain.UpdateStep
import app.notekea.clips.domain.UpdateWebSourcesUseCase
import app.notekea.clips.domain.WebClip
import app.notekea.clips.domain.WebClipWriter
import app.notekea.core.domain.AppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.domain.time.LocalCalendar
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.WebSourcesFolder
import app.notekea.core.presentation.BaseViewModel
import app.notekea.core.web.domain.PageBrowser
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlin.time.Clock

/**
 * "Clip web page…" for the vault at [vaultPath]: the page is downloaded first; when it links pages under its own path
 * the dialog asks whether to clip them too ([ClipSectionUseCase]). Notes go to `Web sources/` under unused names, then
 * open; a failure writes nothing. Pages can weigh megabytes: they are read on [AppDispatchers.default].
 */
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
        // While the vault is open, the web sources are updated when their turn comes (Settings → General).
        launchGuarded(::logError) { showLastUpdate() }

        launchGuarded(::logError) {
            automatic.turns(vaultPath = vaultPath).collect {
                onIntent(
                    ClipIntent.OnUpdate(WebSourcesFolder.PATH, false)
                )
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

    // The address stays the one being clipped until the clip ends: every step of it reads it.
    private fun changeUrl(url: String) = reduceDialog {
        if (it.isBusy) it else it.copy(url = url, error = null, hasWriteFailed = false, section = null)
    }

    private val url: String get() = state.value.dialog.url
        .trim()

    // The page downloaded to see what it links under its path: asked about when it links some, else clipped alone.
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
                    it.copy(
                        step = step,
                        error = (step as? ClipStep.Failed)?.error
                    )
                }

                if (step is ClipStep.Done) written(step.clip)
            }
        }
    }

    // The section again, the links of its pages followed too, then clipped whole.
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

    // One update at a time; the automatic one never takes the place of one the person asked for.
    private fun update(path: RelativePath, isShown: Boolean) {
        // One under way, the automatic one perhaps: asked for again, it only shows itself.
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

            // Nobody is shown the automatic update's end.
            if (!state.value.update.isShown) reduceUpdate { it.copy(step = null) }
        }
    }

    // The automatic update's next turn counts from a run over every source that read at least one page: offline, it is
    // tried again the next time it is looked at.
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

    // [levels]: how deep the section's links were followed, kept in its index for the updates to come. The code
    // review of 2026-12-11: kept in the view model until a section was written, a deep clip that failed or was
    // dismissed left its depth to the next ordinary one.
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

                        written(
                            step.copy(summary = summary),
                            levels
                        )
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

    // The note written opened, or the dialog stays open and says the disk refused it.
    private fun opened(path: RelativePath?) {
        if (path == null) {
            return reduceDialog { it.copy(step = null, progress = null, hasWriteFailed = true) }
        }

        reduceDialog { ClipDialogState() }
        emit(ClipEffect.Opened(path))
    }

    // One browser for every page [block] reads.
    private fun launchReading(onError: (Throwable) -> Unit, block: suspend () -> Unit): Job =
        launchGuarded(onError) { pageBrowser.kept(block) }

    private fun logError(throwable: Throwable) {
        logger.w(throwable) { FAILED_MESSAGE }
        reduceDialog { it.copy(step = null, progress = null) }
    }

    // An update that throws ends as failed: never its dialog on "Looking at the notes…" for good, nor the status bar
    // saying it is still reading.
    private fun updateFailed(throwable: Throwable) {
        logger.w(throwable) { UPDATE_FAILED_MESSAGE }
        reduceUpdate { it.copy(step = null, hasFailed = true) }
    }

    private companion object {
        const val FAILED_MESSAGE = "The page could not be clipped"
        const val UPDATE_FAILED_MESSAGE = "The web sources could not be updated"
    }
}
