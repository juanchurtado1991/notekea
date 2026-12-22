package app.notekea.templates.presentation

import app.notekea.core.notes.domain.VaultTree
import app.notekea.core.presentation.FeedIntent

sealed interface TemplatePickerIntent {
    /** `Mod+T`, the toolbar's Template button or a folder's "New note from template". */
    data class OnOpen(val target: TemplateTarget) : TemplatePickerIntent

    data object OnClose : TemplatePickerIntent

    /** `Enter`: chooses the selected template. */
    data object OnConfirm : TemplatePickerIntent

    data class OnQueryChange(val query: String) : TemplatePickerIntent

    data class OnRowClick(val index: Int) : TemplatePickerIntent

    /** Up or Down in the palette: the selection moves by [step], wrapping around. */
    data class OnSelectionMove(val step: Int) : TemplatePickerIntent

    /** "Create" with no templates folder: makes it with the example template [exampleName] holding [exampleText]. */
    data class OnCreateFolderClick(
        val exampleName: String,
        val exampleText: String
    ) : TemplatePickerIntent

    data class OnTreeChange(val tree: VaultTree) :
        TemplatePickerIntent,
        FeedIntent
}
