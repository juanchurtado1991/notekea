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
import app.notekea.core.domain.Outcome
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.domain.time.LocalCalendar
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.WebSourcesFolder
import app.notekea.core.presentation.BaseViewModel
import kotlinx.coroutines.Job
import kotlin.time.Clock

/**
 * "Clip web page…" (4.4) for the vault at [vaultPath]: the page the user typed is downloaded first; when it links pages
 * under its own path the dialog asks whether to clip only it or them too ([ClipSectionUseCase]). The notes are written
 * to `Web sources/` under names no other note has, then opened; a failure writes nothing.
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
    private val automatic: AutomaticWebUpdate
) : BaseViewModel<ClipState, ClipIntent, ClipEffect>(initialState = ClipState()) {
    private var clipping: Job? = null

    init {
        // While the vault is open, the web sources are updated when their turn comes (Settings → General).
        launchGuarded(onError = ::logError) { showLastUpdate() }

        launchGuarded(onError = ::logError) {
            automatic.turns(vaultPath = vaultPath).collect {
                onIntent(
                    intent = ClipIntent.OnUpdate(path = WebSourcesFolder.PATH, isShown = false)
                )
            }
        }
    }
    private var updating: Job? = null

    override fun handleIntent(intent: ClipIntent) {
        when (intent) {
            ClipIntent.OnOpen -> {
                reduce { ClipState(isOpen = true) }
            }

            is ClipIntent.OnUrlChange -> {
                reduce {
                    it.copy(url = intent.url, error = null, hasWriteFailed = false, section = null)
                }
            }

            ClipIntent.OnClip -> {
                ask()
            }

            ClipIntent.OnClipPage -> {
                clipPage()
            }

            ClipIntent.OnClipSection -> {
                state.value.section?.let { clipWhole(links = it) }
            }

            ClipIntent.OnClipAll -> {
                state.value.section?.let { clipWhole(links = it.everyPage()) }
            }

            is ClipIntent.OnClipDeep -> {
                clipDeep(levels = intent.levels)
            }

            is ClipIntent.OnUpdate -> {
                update(path = intent.path, isShown = intent.isShown)
            }

            ClipIntent.OnUpdateShow -> {
                reduce { it.copy(isUpdateShown = true) }
            }

            ClipIntent.OnUpdateDismiss -> {
                updating?.cancel()
                reduce { it.copy(update = null, isUpdateShown = false) }
            }

            ClipIntent.OnDismiss -> {
                clipping?.cancel()
                reduce { ClipState() }
            }
        }
    }

    private val url: String get() = state.value.url.trim()

    // The page downloaded to see what it links under its path: asked about when it links some, else clipped alone.
    private fun ask() {
        if (!state.value.canClip) return

        clipping = launchGuarded(onError = ::logError) {
            reduce { it.copy(step = ClipStep.Fetching, error = null, hasWriteFailed = false) }

            when (val found = findSection(url = url)) {
                is Outcome.Failure -> {
                    reduce { it.copy(step = null, error = found.error) }
                }

                is Outcome.Success -> {
                    val links = found.value

                    if (links.urls.isEmpty()) {
                        clipPage()
                    } else {
                        val summary = describeSection(links = links)
                        reduce { it.copy(step = null, section = links, sectionSummary = summary) }
                    }
                }
            }
        }
    }

    private fun clipPage() {
        reduce { it.copy(section = null) }

        clipping = launchGuarded(onError = ::logError) {
            clipWebPage(url = url).collect { step ->
                reduce {
                    it.copy(
                        step = step,
                        error = (step as? ClipStep.Failed)?.error
                    )
                }

                if (step is ClipStep.Done) written(clip = step.clip)
            }
        }
    }

    // The section again, the links of its pages followed too, then clipped whole.
    private fun clipDeep(levels: Int) {
        clipping = launchGuarded(onError = ::logError) {
            reduce { it.copy(step = ClipStep.Fetching, section = null) }

            val found = findSection(url = url, depth = levels)

            reduce { it.copy(step = null) }

            when (found) {
                is Outcome.Success -> clipWhole(links = found.value, levels = levels)
                is Outcome.Failure -> reduce { it.copy(error = found.error) }
            }
        }
    }

    // One update at a time; the automatic one never takes the place of one the person asked for.
    private fun update(path: RelativePath, isShown: Boolean) {
        // One under way, the automatic one perhaps: asked for again, it only shows itself.
        if (updating?.isActive == true) {
            if (isShown) reduce { it.copy(isUpdateShown = true) }
            return
        }

        reduce { it.copy(update = null, isUpdateShown = isShown, hasUpdateFailed = false) }

        updating = launchGuarded(onError = ::updateFailed) {
            updateWebSources(
                vaultPath = vaultPath,
                target = path,
                today = today()
            ).collect { step ->
                reduce { it.copy(update = step) }
                if (step is UpdateStep.Done) finished(done = step)
            }

            // Nobody is shown the automatic update's end.
            if (!state.value.isUpdateShown) reduce { it.copy(update = null) }
        }
    }

    // The editors read the rewritten notes again, and the automatic update's next turn counts from a run that read
    // at least one page: offline, it is tried again the next time it is looked at.
    private suspend fun finished(done: UpdateStep.Done) {
        if (done.originals.isNotEmpty()) {
            emit(effect = ClipEffect.Rewritten(originals = done.originals))
        }

        val read = done.updated.size + done.added.size + done.unchanged
        if (read > 0 || done.failed == 0) automatic.done(vaultPath = vaultPath)
        reduce { it.copy(hasUpdateFailed = read == 0 && done.failed > 0) }
        showLastUpdate()
    }

    private suspend fun showLastUpdate() {
        val days = automatic.daysSinceLast(vaultPath = vaultPath)
        reduce { it.copy(daysSinceUpdate = days) }
    }

    // [levels]: how deep the section's links were followed, kept in its index for the updates to come. The code
    // review of 2026-12-11: kept in the view model until a section was written, a deep clip that failed or was
    // dismissed left its depth to the next ordinary one.
    private fun clipWhole(links: SectionLinks, levels: Int = 1) {
        clipping = launchGuarded(onError = ::logError) {
            clipSection(url = url, links = links).collect { step ->
                when (step) {
                    is SectionStep.Clipping -> {
                        reduce { it.copy(progress = step, section = null) }
                    }

                    is SectionStep.Failed -> {
                        reduce { it.copy(progress = null, error = step.error) }
                    }

                    is SectionStep.Done -> {
                        val summary = state.value.sectionSummary

                        written(
                            done = step.copy(summary = summary),
                            levels = levels
                        )
                    }
                }
            }
        }
    }

    private suspend fun written(clip: WebClip) {
        val path = webClipWriter.page(vaultPath = vaultPath, clip = clip, today = today())
        opened(path = path)
    }

    private suspend fun written(done: SectionStep.Done, levels: Int) {
        val path = webClipWriter.section(
            vaultPath = vaultPath,
            done = done,
            today = today(),
            levels = levels
        )

        opened(path = path)
    }

    // The note written opened, or the dialog stays open and says the disk refused it.
    private fun opened(path: RelativePath?) {
        if (path == null) {
            return reduce { it.copy(step = null, progress = null, hasWriteFailed = true) }
        }

        reduce { ClipState() }
        emit(effect = ClipEffect.Opened(path = path))
    }

    private fun today(): String = CalendarDate.today(
        localCalendar = localCalendar,
        clock = clock
    ).iso

    private fun logError(throwable: Throwable) {
        logger.w(throwable = throwable) { FAILED_MESSAGE }
        reduce { it.copy(step = null, progress = null) }
    }

    // An update that throws ends as failed: never its dialog on "Looking at the notes…" for good, nor the status bar
    // saying it is still reading.
    private fun updateFailed(throwable: Throwable) {
        logger.w(throwable = throwable) { UPDATE_FAILED_MESSAGE }
        reduce { it.copy(update = null, hasUpdateFailed = true) }
    }

    private companion object {
        const val FAILED_MESSAGE = "The page could not be clipped"
        const val UPDATE_FAILED_MESSAGE = "The web sources could not be updated"
    }
}
