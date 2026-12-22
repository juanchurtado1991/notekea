package app.notekea.search.presentation.index

import app.notekea.core.domain.Outcome
import app.notekea.core.domain.time.DescribeElapsedTimeUseCase
import app.notekea.core.notes.domain.NoteFile
import app.notekea.core.notes.domain.index.IndexRunError
import app.notekea.core.notes.domain.index.VectorIndex
import app.notekea.core.presentation.BaseViewModel
import app.notekea.search.domain.IndexProgress
import app.notekea.search.domain.IndexStateStore
import app.notekea.search.domain.IndexVaultUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

/**
 * Keeps the index of the vault at [vaultPath] up to date while open: every notes change starts a run a moment later,
 * stopping the previous one, which resumes where it was. An index another Notekea holds is retried later.
 */
class SearchIndexViewModel(
    private val vaultPath: String,
    private val indexVault: IndexVaultUseCase,
    private val vectorIndex: VectorIndex,
    private val indexStateStore: IndexStateStore,
    private val describeElapsedTime: DescribeElapsedTimeUseCase,
    private val clock: Clock
) : BaseViewModel<SearchIndexState, SearchIndexIntent, Nothing>(SearchIndexState()) {
    private var notes: List<NoteFile>? = null
    private var run: Job? = null
    private var lastRunAt: Instant? = null
    private var isRebuildAsked = false

    override fun handleIntent(intent: SearchIndexIntent) {
        when (intent) {
            is SearchIndexIntent.OnNotesChange -> {
                if (intent.isLoaded) {
                    notes = intent.notes
                    start(CHANGE_DELAY)
                }
            }

            SearchIndexIntent.OnDetailsToggle -> {
                toggleDetails()
            }

            SearchIndexIntent.OnDetailsDismiss -> {
                reduce { it.copy(isDetailsOpen = false) }
            }

            SearchIndexIntent.OnRebuildClick -> {
                rebuild()
            }

            SearchIndexIntent.OnNoticeDismiss -> {
                reduce { it.copy(isNoticeDismissed = true) }
            }
        }
    }

    /** Opens or closes the details, refreshing how long ago the last run was when they open. */
    private fun toggleDetails() {
        val lastRun = lastRunAt?.let { describeElapsedTime(it) }

        reduce {
            it.copy(
                isDetailsOpen = !it.isDetailsOpen,
                lastRun = lastRun
            )
        }
    }

    /** Stops the current run and starts another [after] a delay, so a burst of changes starts one run. */
    private fun start(after: Duration) {
        val current = notes ?: return

        replaceRun {
            delay(after)
            if (isRebuildAsked) rebuildNow() else runOnce(current)
        }
    }

    /** Stops the current run and does [work] once it has ended, so two never touch the index at the same time. */
    private fun replaceRun(work: suspend () -> Unit) {
        val previous = run
        previous?.cancel()

        run = launchGuarded(::logUnexpectedError) {
            previous?.join()
            work()
        }
    }

    private suspend fun runOnce(notes: List<NoteFile>) {
        val isFirstRun = indexStateStore.read(vaultPath).isEmpty()
        val startedAt = clock.now()

        reduce { it.copy(true, isFirstRun = isFirstRun, error = null) }

        var last: IndexProgress? = null
        var doneBefore: Int? = null

        indexVault(vaultPath = vaultPath, notes = notes).collect { progress ->
            last = progress
            val before = doneBefore ?: progress.done.also { doneBefore = it }
            val remaining = remaining(progress, before, startedAt)
            reduce { it.copy(progress = progress, remaining = remaining) }
        }

        finish(startedAt, notes.size, last)
    }

    private fun finish(startedAt: Instant, notes: Int, progress: IndexProgress?) {
        val now = clock.now()
        val changedSomething = (progress?.total ?: 0) > 0

        progress?.skipped.orEmpty().forEach { note ->
            note.cause?.let {
                logger.e(it) { UNEXPECTED_ERROR_MESSAGE }
            }
        }

        if (changedSomething) lastRunAt = now

        reduce {
            it.copy(
                false,
                remaining = null,
                error = progress?.error,
                readyNotes = notes - progress?.skipped.orEmpty().size,
                took = if (changedSomething) now - startedAt else it.took
            )
        }

        if (progress?.error == IndexRunError.Index) start(RETRY_DELAY)
    }

    /**
     * About how long the run has left, at the pace of the notes it did itself ([doneBefore] came from an earlier run);
     * null before its first one.
     */
    private fun remaining(progress: IndexProgress, doneBefore: Int, since: Instant): Duration? {
        val doneNow = progress.done - doneBefore
        val hasNoEstimate = doneNow <= 0 || progress.done >= progress.total
        if (hasNoEstimate) return null
        return (clock.now() - since) / doneNow * (progress.total - progress.done)
    }

    /** A change of the notes may replace this run before it begins: [isRebuildAsked] makes the next run rebuild. */
    private fun rebuild() {
        isRebuildAsked = true
        replaceRun { rebuildNow() }
        reduce { it.copy(isDetailsOpen = false, isNoticeDismissed = false) }
    }

    private suspend fun rebuildNow() {
        if (forgetIndex()) {
            notes?.let { runOnce(it) }
        } else {
            reduce { it.copy(false, error = IndexRunError.Index) }
        }
    }

    /**
     * Forgets what the index holds, returning whether it could. The state goes first and nothing stops halfway: a state
     * saying "done" over an empty index would keep notes out of it for good.
     */
    private suspend fun forgetIndex(): Boolean = withContext(NonCancellable) {
        isRebuildAsked = false

        indexStateStore.clear(vaultPath) &&
            vectorIndex.clear(vaultPath = vaultPath) is Outcome.Success
    }

    private fun logUnexpectedError(throwable: Throwable) {
        logger.e(throwable) { UNEXPECTED_ERROR_MESSAGE }
        reduce { it.copy(false, error = IndexRunError.Index) }
    }

    private companion object {
        const val UNEXPECTED_ERROR_MESSAGE = "Unexpected error indexing the vault"

        // A save writes the note, then the tree reports it: one run for the burst, well within 2 s.
        val CHANGE_DELAY = 300.milliseconds
        val RETRY_DELAY = 30_000.milliseconds
    }
}
