package app.notekea.feature.tree.presentation.model

import app.notekea.core.common.files.RelativePath

sealed interface BookmarkIntent : VaultTreeIntent {
    data class OnToggle(val path: RelativePath) : BookmarkIntent

    data class OnMove(val from: Int, val to: Int) : BookmarkIntent

    data class OnRemove(val path: RelativePath) : BookmarkIntent

    data class OnClick(val path: RelativePath) : BookmarkIntent

    data object OnStoreChange : BookmarkIntent

    data object OnSectionToggle : BookmarkIntent
}
