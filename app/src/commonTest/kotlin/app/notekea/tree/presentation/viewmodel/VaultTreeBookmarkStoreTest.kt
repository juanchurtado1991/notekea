package app.notekea.tree.presentation.viewmodel

import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.path
import app.notekea.tree.domain.Bookmarks
import app.notekea.tree.presentation.model.BookmarkIntent
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Bookmarks saved by the chat while the vault is open are not overwritten by the tree's own copy. */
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

        assertEquals(
            listOf(path(ROADMAP)),
            viewModel.state.value.bookmarks.paths
        )
    }
}
