package app.notekea.feature.tree.presentation.tags

import app.notekea.core.ui.mvi.FeedIntent

sealed interface TagPickerIntent {
    data class OnOpen(val query: String = "") : TagPickerIntent

    data object OnClose : TagPickerIntent

    data object OnConfirm : TagPickerIntent

    data class OnQueryChange(val query: String) : TagPickerIntent

    data class OnRowClick(val index: Int) : TagPickerIntent

    data class OnSelectionMove(val step: Int) : TagPickerIntent

    data class OnTagsChange(val tags: List<String>) :
        TagPickerIntent,
        FeedIntent
}
