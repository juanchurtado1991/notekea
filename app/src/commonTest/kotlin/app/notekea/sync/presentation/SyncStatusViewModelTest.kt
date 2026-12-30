package app.notekea.sync.presentation

import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.ViewModelTestBase
import app.notekea.sync.domain.ConflictChoice
import app.notekea.sync.domain.FakeVaultSync
import app.notekea.sync.domain.SyncStatus
import app.notekea.sync.domain.VaultSyncs
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class SyncStatusViewModelTest : ViewModelTestBase() {
    private val sync = FakeVaultSync()
    private val store = FakeNoteContentStore()

    @Test
    fun `a conflict stays on the banner and under review while the vault syncs again`() = runTest(testDispatcher) {
        store.texts[PLAN] = "theirs"
        store.texts[RelativePath("Plan (conflict).md")] = "mine"

        val viewModel = SyncStatusViewModel(
            VAULT,
            VaultSyncs { sync },
            store
        )

        sync.status.value = SyncStatus.Conflict(listOf(PLAN))
        advanceUntilIdle()

        viewModel.onIntent(SyncStatusIntent.OnReview(PLAN))
        sync.status.value = SyncStatus.Syncing
        advanceUntilIdle()
        val whileSyncing = viewModel.state.value

        viewModel.onIntent(SyncStatusIntent.OnChoose(ConflictChoice.MINE))
        sync.status.value = SyncStatus.UpToDate
        advanceUntilIdle()

        assertEquals(
            listOf<Any?>(
                listOf(PLAN),
                ConflictReview(PLAN, "mine", "theirs"),
                emptyList<RelativePath>(),
                null,
                listOf("start", "resolve Plan.md MINE")
            ),
            listOf(
                whileSyncing.conflicts,
                whileSyncing.review,
                viewModel.state.value.conflicts,
                viewModel.state.value.review,
                sync.calls
            )
        )
    }

    @Test
    fun `the files left out for their size show until OK, which tells the engine they were read`() =
        runTest(testDispatcher) {
            val viewModel = SyncStatusViewModel(
                VAULT,
                VaultSyncs { sync },
                store
            )

            sync.leftOut.value = listOf(FILM)
            advanceUntilIdle()
            val shown = viewModel.state.value.leftOut

            viewModel.onIntent(SyncStatusIntent.OnLeftOutDismiss)
            advanceUntilIdle()

            assertEquals(
                listOf(listOf(FILM), emptyList(), listOf("start", "acknowledge")),
                listOf(shown, viewModel.state.value.leftOut, sync.calls)
            )
        }

    private companion object {
        const val VAULT = "/vaults/Notes"
        val PLAN = RelativePath("Plan.md")
        val FILM = RelativePath("Videos/Film.mp4")
    }
}
