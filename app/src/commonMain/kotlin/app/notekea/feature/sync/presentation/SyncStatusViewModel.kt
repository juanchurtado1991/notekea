package app.notekea.feature.sync.presentation

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.NoteContentStore
import app.notekea.core.ui.mvi.BaseViewModel
import app.notekea.feature.sync.domain.ConflictChoice
import app.notekea.feature.sync.domain.ConflictCopies
import app.notekea.feature.sync.domain.GoneChoice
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
                reduce { after(status, it) }
            }
        }

        launchLogged(FAILED_MESSAGE, Severity.Warn) {
            engine.isTokenUnkept.collect { isUnkept ->
                reduce { it.copy(isTokenUnkept = isUnkept) }
            }
        }

        launchLogged(FAILED_MESSAGE, Severity.Warn) {
            engine.leftOut.collect { files ->
                reduce { it.copy(leftOut = files) }
            }
        }

        launchLogged(FAILED_MESSAGE, Severity.Warn) {
            engine.keptHere.collect { files ->
                reduce { it.copy(keptHere = files) }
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

            SyncStatusIntent.OnGoneShow -> {
                reduce { it.copy(isGoneShown = true) }
            }

            SyncStatusIntent.OnGoneDismiss -> {
                reduce { it.copy(isGoneShown = false) }
            }

            is SyncStatusIntent.OnGoneChoose -> {
                settleGone(intent.choice)
            }

            SyncStatusIntent.OnTokenDismiss -> {
                engine.acknowledgeToken()
            }

            SyncStatusIntent.OnLeftOutDismiss -> {
                launchLogged(FAILED_MESSAGE, Severity.Warn) { engine.acknowledgeLeftOut() }
            }

            is SyncStatusIntent.OnKeptHereSettle -> {
                launchLogged(FAILED_MESSAGE, Severity.Warn) { engine.acknowledgeKeptHere(intent.isShared) }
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

            val isKeptHere = engine.isKeptHere(note)

            reduce {
                it.copy(review = ConflictReview(note, mine, theirs, isKeptHere))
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

    private fun settleGone(choice: GoneChoice) {
        val notes = state.value.gone
        reduce { it.copy(isGoneShown = false) }

        launchLogged(FAILED_MESSAGE, Severity.Warn) { engine.settleGone(notes, choice) }
    }

    private fun after(status: SyncStatus, before: SyncStatusState): SyncStatusState {
        if (status == SyncStatus.Syncing) {
            return before.copy(status = status, unfinished = null, isRepairShown = false)
        }

        // The list may have grown meanwhile, and only what the person saw is agreed to.
        val gone = (status as? SyncStatus.NotesGone)?.notes.orEmpty()

        return before.copy(
            status = status,
            conflicts = (status as? SyncStatus.Conflict)?.notes.orEmpty(),
            unfinished = (status as? SyncStatus.Interrupted)?.changedHere,
            isRepairShown = before.isRepairShown && status is SyncStatus.Interrupted,
            gone = gone,
            isGoneShown = before.isGoneShown && gone == before.gone,
            unreadable = (status as? SyncStatus.FolderUnreadable)?.folder,
            unread = (status as? SyncStatus.FilesUnread)?.files.orEmpty()
        )
    }

    private companion object {
        const val FAILED_MESSAGE = "Sync could not be followed"
    }
}
