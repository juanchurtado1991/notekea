package app.notekea.templates.presentation

import app.notekea.core.notes.domain.VaultTree
import app.notekea.core.presentation.FeedIntent

sealed interface TemplatePickerIntent {
    data class OnOpen(val target: TemplateTarget) : TemplatePickerIntent

    data object OnClose : TemplatePickerIntent

    data object OnConfirm : TemplatePickerIntent

    data class OnQueryChange(val query: String) : TemplatePickerIntent

    data class OnRowClick(val index: Int) : TemplatePickerIntent

    data class OnSelectionMove(val step: Int) : TemplatePickerIntent

    data class OnCreateFolderClick(val exampleName: String, val exampleText: String) : TemplatePickerIntent

    data class OnTreeChange(val tree: VaultTree) :
        TemplatePickerIntent,
        FeedIntent
}
