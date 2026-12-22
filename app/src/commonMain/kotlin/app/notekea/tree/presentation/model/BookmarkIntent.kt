package app.notekea.tree.presentation.model

import app.notekea.core.notes.domain.RelativePath

sealed interface BookmarkIntent : VaultTreeIntent {
    /** Bookmarks [path] (a note, a folder or another file), or removes its bookmark when it has one. */
    data class OnToggle(val path: RelativePath) : BookmarkIntent

    data class OnMove(
        val from: Int,
        val to: Int
    ) : BookmarkIntent

    /** Remove on a bookmark whose entry is gone, or on any bookmark's menu. */
    data class OnRemove(val path: RelativePath) : BookmarkIntent

    /** A bookmark was clicked: its entry is selected in the tree and opens in a tab. */
    data class OnClick(val path: RelativePath) : BookmarkIntent

    /** Something else (the chat) changed the saved bookmarks: the list is read again. */
    data object OnStoreChange : BookmarkIntent

    data object OnSectionToggle : BookmarkIntent
}
