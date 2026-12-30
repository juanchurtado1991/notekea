package app.notekea.feature.sync.presentation

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.NoteContentStore
import app.notekea.core.ui.mvi.BaseViewModel
import app.notekea.feature.sync.domain.ConflictChoice
import app.notekea.feature.sync.domain.ConflictCopies
import app.notekea.feature.sync.domain.RepairChoice
import app.notekea.feature.sync.domain.SyncStatus
import app.notekea.feature.sync.domain.VaultSyncs
import co.touchlab.kermit.Severity

class SyncStatusViewModel(
    private val vaultPath: String,
    engines: VaultSyncs,
    private val noteContentStore: NoteContentStore
) : BaseViewModel<SyncStatusState, SyncStatusIntent, SyncStatusEffect>(SyncStatusState()) {
    private val engine = engines.of(vaultPath)

    init {
        engine.start()

        launchLogged(FAILED_MESSAGE, Severity.Warn) {
            engine.status.collect { status ->
                reduce {
                    it.copy(
                        status,
                        conflictsAfter(status, it.conflicts),
                        unfinished = (status as? SyncStatus.Interrupted)?.changedHere,
                        isRepairShown = it.isRepairShown && status is SyncStatus.Interrupted
                    )
                }
            }
        }

        launchLogged(FAILED_MESSAGE, Severity.Warn) {
            engine.leftOut.collect { files ->
                reduce { it.copy(leftOut = files) }
            }
        }
    }

    override fun handleIntent(intent: SyncStatusIntent) {
        when (intent) {
            SyncStatusIntent.OnOpenSettings -> {
                emit(SyncStatusEffect.OpenSettings)
            }

            is SyncStatusIntent.OnReview -> {
                review(intent.note)
            }

            is SyncStatusIntent.OnChoose -> {
                choose(intent.choice)
            }

            SyncStatusIntent.OnReviewDismiss -> {
                reduce { it.copy(review = null) }
            }

            SyncStatusIntent.OnRepairShow -> {
                reduce { it.copy(isRepairShown = true) }
            }

            SyncStatusIntent.OnRepairDismiss -> {
                reduce { it.copy(isRepairShown = false) }
            }

            is SyncStatusIntent.OnRepair -> {
                repair(intent.choice)
            }

            SyncStatusIntent.OnLeftOutDismiss -> {
                launchLogged(FAILED_MESSAGE, Severity.Warn) { engine.acknowledgeLeftOut() }
            }
        }
    }

    override fun onCleared() {
        engine.stop()
        super.onCleared()
    }

    private fun review(note: RelativePath) {
        launchLogged(FAILED_MESSAGE, Severity.Warn) {
            val theirs = noteContentStore.read(vaultPath, note).orEmpty()

            val mine = noteContentStore
                .read(vaultPath, ConflictCopies.copyOf(note))
                .orEmpty()

            reduce {
                it.copy(review = ConflictReview(note, mine, theirs))
            }
        }
    }

    private fun choose(choice: ConflictChoice) {
        val note = state.value.review?.note ?: return
        reduce { it.copy(review = null) }

        launchLogged(FAILED_MESSAGE, Severity.Warn) {
            engine.resolve(note, choice)
        }
    }

    private fun repair(choice: RepairChoice) {
        reduce { it.copy(isRepairShown = false) }

        launchLogged(FAILED_MESSAGE, Severity.Warn) { engine.repair(choice) }
    }

    private fun conflictsAfter(status: SyncStatus, before: List<RelativePath>): List<RelativePath> = when (status) {
        is SyncStatus.Conflict -> status.notes
        SyncStatus.Syncing -> before
        else -> emptyList()
    }

    private companion object {
        const val FAILED_MESSAGE = "Sync could not be followed"
    }
}
