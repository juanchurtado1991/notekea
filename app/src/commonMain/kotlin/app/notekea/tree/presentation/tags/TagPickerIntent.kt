package app.notekea.tree.presentation.tags

import app.notekea.core.presentation.FeedIntent

sealed interface TagPickerIntent {
    /** The toolbar's Tag button, with the selected text as the first search. */
    data class OnOpen(val query: String = "") : TagPickerIntent

    data object OnClose : TagPickerIntent

    /** `Enter`: adds the selected tag. */
    data object OnConfirm : TagPickerIntent

    data class OnQueryChange(val query: String) : TagPickerIntent

    data class OnRowClick(val index: Int) : TagPickerIntent

    /** Up or Down in the palette: the selection moves by [step], wrapping around. */
    data class OnSelectionMove(val step: Int) : TagPickerIntent

    /** The vault's tags, most used first, sent whenever the tree changes. */
    data class OnTagsChange(val tags: List<String>) :
        TagPickerIntent,
        FeedIntent
}
