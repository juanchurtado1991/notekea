package app.notekea.feature.search.presentation.index

import app.notekea.core.common.Outcome
import app.notekea.core.common.time.DescribeElapsedTimeUseCase
import app.notekea.core.notes.domain.files.NoteFile
import app.notekea.core.notes.domain.index.IndexRunError
import app.notekea.core.notes.domain.index.VectorIndex
import app.notekea.core.ui.mvi.BaseViewModel
import app.notekea.feature.search.domain.index.IndexProgress
import app.notekea.feature.search.domain.index.IndexStateStore
import app.notekea.feature.search.domain.index.IndexVaultUseCase
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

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

    // An index damaged again as soon as it is made waits like a busy one, or it would be made without end.
    private var isNewlyMade = false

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

    private fun toggleDetails() {
        val lastRun = lastRunAt?.let { describeElapsedTime(it) }

        reduce {
            it.copy(isDetailsOpen = !it.isDetailsOpen, lastRun = lastRun)
        }
    }

    private fun start(after: Duration) {
        val current = notes ?: return

        replaceRun {
            delay(after)
            if (isRebuildAsked) rebuildNow() else runOnce(current)
        }
    }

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

        when (progress?.error) {
            IndexRunError.Damaged -> {
                isRebuildAsked = !isNewlyMade
                start(if (isNewlyMade) RETRY_DELAY else Duration.ZERO)
            }

            IndexRunError.Index -> {
                start(RETRY_DELAY)
            }

            IndexRunError.Model, null -> {
                isNewlyMade = false
            }
        }
    }

    private fun remaining(progress: IndexProgress, doneBefore: Int, since: Instant): Duration? {
        val doneNow = progress.done - doneBefore
        val hasNoEstimate = doneNow <= 0 || progress.done >= progress.total
        if (hasNoEstimate) return null
        return (clock.now() - since) / doneNow * (progress.total - progress.done)
    }

    private fun rebuild() {
        isRebuildAsked = true
        replaceRun { rebuildNow() }
        reduce { it.copy(isDetailsOpen = false, isNoticeDismissed = false) }
    }

    private suspend fun rebuildNow() {
        val isForDamage = state.value.error == IndexRunError.Damaged

        if (forgetIndex()) {
            isNewlyMade = true
            notes?.let { runOnce(it) }
        } else {
            reduce { it.copy(false, error = IndexRunError.Index) }
            if (isForDamage) start(RETRY_DELAY)
        }
    }

    /**
     * The state is cleared first and nothing stops halfway, or "done" over an empty index would keep notes out for
     * good.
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

        val CHANGE_DELAY = 300.milliseconds
        val RETRY_DELAY = 30_000.milliseconds
    }
}
