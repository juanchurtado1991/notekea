package app.notekea.tree.presentation.viewmodel

import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.tree.domain.Bookmarks
import app.notekea.tree.presentation.model.BookmarkIntent
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Bookmarks saved by someone else than the tree (the chat's BOOKMARK step) while the vault is open (code review
 * 2026-12-11): the tree saved its own copy over them at its next change, and the chat's bookmark was gone.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class VaultTreeBookmarkStoreTest : VaultTreeViewModelTestBase() {
    @Test
    fun `a bookmark saved behind the tree's back is kept by its next change, and shown`() =
        runTreeTest {
            val viewModel = startedViewModel()
            bookmarkStore.saved[VAULT] = Bookmarks(paths = listOf(path(ROADMAP)))

            viewModel.onIntent(intent = BookmarkIntent.OnToggle(path = path(WELCOME)))
            advanceUntilIdle()

            val both = listOf(path(ROADMAP), path(WELCOME))

            assertEquals(
                expected = both to both,
                actual = bookmarkStore.saved.getValue(VAULT).paths to
                    viewModel.state.value.bookmarks.paths
            )
        }

    @Test
    fun `the bookmarks are read again when the store says they changed`() = runTreeTest {
        val viewModel = startedViewModel()
        bookmarkStore.saved[VAULT] = Bookmarks(paths = listOf(path(ROADMAP)))

        viewModel.onIntent(intent = BookmarkIntent.OnStoreChange)
        advanceUntilIdle()

        assertEquals(
            expected = listOf(path(ROADMAP)),
            actual = viewModel.state.value.bookmarks.paths
        )
    }
}
