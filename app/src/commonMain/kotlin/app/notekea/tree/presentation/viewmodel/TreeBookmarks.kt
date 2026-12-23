package app.notekea.tree.presentation.viewmodel

import app.notekea.tree.domain.BookmarkStore
import app.notekea.tree.domain.Bookmarks
import app.notekea.tree.presentation.model.BookmarkIntent
import app.notekea.tree.presentation.model.VaultTreeState

/**
 * The vault's bookmarks; a change is applied to the saved list, never to the copy shown,
 * since the chat writes bookmarks too.
 */
internal class TreeBookmarks(
    private val host: TreeHost,
    private val vaultPath: String,
    private val bookmarkStore: BookmarkStore
) {
    private var pending = 0

    suspend fun load() {
        val bookmarks = bookmarkStore.read(vaultPath)
        host.reduce { it.copy(bookmarks = bookmarks) }
    }

    fun onIntent(intent: BookmarkIntent) {
        when (intent) {
            is BookmarkIntent.OnToggle -> {
                change { it.toggled(intent.path) }
            }

            is BookmarkIntent.OnMove -> {
                change { it.moved(intent.from, intent.to) }
            }

            is BookmarkIntent.OnRemove -> {
                change { it.without(intent.path) }
            }

            is BookmarkIntent.OnClick -> {
                host.reveal(intent.path)
            }

            BookmarkIntent.OnStoreChange -> {
                change { it }
            }

            BookmarkIntent.OnSectionToggle -> {
                host.reduce { it.copy(isBookmarksExpanded = !it.isBookmarksExpanded) }
            }
        }
    }

    /**
     * Changes the bookmarks: shown at once, then made to the saved ones and saved; the list shown becomes
     * the saved one when no other change waits.
     */
    fun change(transform: (Bookmarks) -> Bookmarks) {
        host.reduce { it.copy(bookmarks = transform(it.bookmarks)) }
        pending++

        host.launch {
            val changed = try {
                bookmarkStore.update(vaultPath, transform)
            } finally {
                pending--
            }

            if (pending == 0) host.reduce { it.copy(bookmarks = changed) }
        }
    }
}
