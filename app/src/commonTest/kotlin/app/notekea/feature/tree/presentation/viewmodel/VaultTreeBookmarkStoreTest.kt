package app.notekea.feature.tree.presentation.viewmodel

import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.path
import app.notekea.feature.tree.domain.bookmarks.Bookmarks
import app.notekea.feature.tree.presentation.model.BookmarkIntent
import app.notekea.feature.tree.presentation.model.VaultTreeIntent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class VaultTreeBookmarkStoreTest : VaultTreeViewModelTestBase() {
    @Test
    fun `a bookmark saved behind the tree's back is kept by its next change, and shown`() = runTest(testDispatcher) {
        val viewModel = startedViewModel()
        bookmarkStore.saved[VAULT] = Bookmarks(listOf(path(ROADMAP)))

        viewModel.onIntent(BookmarkIntent.OnToggle(path(WELCOME)))
        advanceUntilIdle()

        val both = listOf(path(ROADMAP), path(WELCOME))

        assertEquals(
            both to both,
            bookmarkStore.saved.getValue(VAULT).paths to
                viewModel.state.value.bookmarks.paths
        )
    }

    @Test
    fun `the bookmarks are read again when the store says they changed`() = runTest(testDispatcher) {
        val viewModel = startedViewModel()
        bookmarkStore.saved[VAULT] = Bookmarks(listOf(path(ROADMAP)))

        viewModel.onIntent(BookmarkIntent.OnStoreChange)
        advanceUntilIdle()

        assertEquals(listOf(path(ROADMAP)), viewModel.state.value.bookmarks.paths)
    }

    @Test
    fun `closing waits for a bookmark just changed to be saved`() = runTest(testDispatcher) {
        val viewModel = startedViewModel()
        val closed = CompletableDeferred<Unit>()
        bookmarkStore.gate.close()

        viewModel.onIntent(BookmarkIntent.OnToggle(path(WELCOME)))
        viewModel.onIntent(VaultTreeIntent.OnFlushRequest(closed))
        advanceUntilIdle()
        val whileSaving = closed.isCompleted
        bookmarkStore.gate.open()
        closed.await()

        assertEquals(false to listOf(path(WELCOME)), whileSaving to bookmarkStore.saved.getValue(VAULT).paths)
    }
}
