package app.notekea.feature.sync.presentation

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.ui.mvi.ViewModelTestBase
import app.notekea.feature.sync.domain.ConflictChoice
import app.notekea.feature.sync.domain.FakeVaultSync
import app.notekea.feature.sync.domain.GoneChoice
import app.notekea.feature.sync.domain.SyncStatus
import app.notekea.feature.sync.domain.VaultSyncs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest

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

    @Test
    fun `the files kept here show until answered, those not read are named, and a private version says it is`() =
        runTest(testDispatcher) {
            sync.privateNotes = setOf(PLAN)
            val viewModel = SyncStatusViewModel(VAULT, VaultSyncs { sync }, store)

            sync.keptHere.value = listOf(PLAN)
            sync.status.value = SyncStatus.FilesUnread(listOf(FILM))
            viewModel.onIntent(SyncStatusIntent.OnReview(PLAN))
            advanceUntilIdle()
            val shown = viewModel.state.value

            viewModel.onIntent(SyncStatusIntent.OnKeptHereSettle(isShared = false))
            sync.status.value = SyncStatus.UpToDate
            advanceUntilIdle()
            val after = viewModel.state.value

            assertEquals(
                listOf<Any?>(listOf(PLAN), listOf(FILM), true, emptyList<RelativePath>(), emptyList<RelativePath>()),
                listOf(shown.keptHere, shown.unread, shown.review?.isKeptHere, after.keptHere, after.unread)
            )
        }

    @Test
    fun `the files gone stay on the banner while the vault syncs again, and the answer is for those shown`() =
        runTest(testDispatcher) {
            val viewModel = SyncStatusViewModel(VAULT, VaultSyncs { sync }, store)

            sync.status.value = SyncStatus.NotesGone(listOf(PLAN, FILM))
            advanceUntilIdle()
            viewModel.onIntent(SyncStatusIntent.OnGoneShow)
            sync.status.value = SyncStatus.Syncing
            advanceUntilIdle()
            val whileSyncing = viewModel.state.value

            viewModel.onIntent(SyncStatusIntent.OnGoneChoose(GoneChoice.DELETE))
            sync.status.value = SyncStatus.UpToDate
            advanceUntilIdle()
            val after = viewModel.state.value

            assertEquals(
                listOf<Any?>(
                    listOf(PLAN, FILM) to true,
                    emptyList<RelativePath>() to false,
                    listOf("start", "settle gone Plan.md, Videos/Film.mp4 DELETE")
                ),
                listOf(
                    whileSyncing.gone to whileSyncing.isGoneShown,
                    after.gone to after.isGoneShown,
                    sync.calls
                )
            )
        }

    @Test
    fun `a folder that cannot be read is named while the vault tries again, until it can`() = runTest(testDispatcher) {
        val viewModel = SyncStatusViewModel(VAULT, VaultSyncs { sync }, store)
        val steps = listOf(SyncStatus.FolderUnreadable(TRIPS), SyncStatus.Syncing, SyncStatus.UpToDate)

        val named = steps.map {
            sync.status.value = it
            advanceUntilIdle()
            viewModel.state.value.unreadable
        }

        assertEquals(listOf(TRIPS, TRIPS, null), named)
    }

    @Test
    fun `a token the keychain did not keep is told until OK`() = runTest(testDispatcher) {
        val viewModel = SyncStatusViewModel(VAULT, VaultSyncs { sync }, store)
        sync.isTokenUnkept.value = true
        advanceUntilIdle()
        val told = viewModel.state.value.isTokenUnkept

        viewModel.onIntent(SyncStatusIntent.OnTokenDismiss)
        advanceUntilIdle()

        assertEquals(
            listOf<Any?>(true, false, listOf("start", "acknowledge token")),
            listOf(told, viewModel.state.value.isTokenUnkept, sync.calls)
        )
    }

    @Test
    fun `a longer list of files gone closes the question, which was about the shorter one`() = runTest(testDispatcher) {
        val viewModel = SyncStatusViewModel(VAULT, VaultSyncs { sync }, store)
        sync.status.value = SyncStatus.NotesGone(listOf(PLAN, FILM))
        advanceUntilIdle()
        viewModel.onIntent(SyncStatusIntent.OnGoneShow)

        sync.status.value = SyncStatus.NotesGone(listOf(PLAN, FILM, RelativePath("Other.md")))
        advanceUntilIdle()

        assertEquals(3 to false, viewModel.state.value.gone.size to viewModel.state.value.isGoneShown)
    }

    private companion object {
        const val VAULT = "/vaults/Notes"
        val PLAN = RelativePath("Plan.md")
        val FILM = RelativePath("Videos/Film.mp4")
        val TRIPS = RelativePath("Trips")
    }
}
