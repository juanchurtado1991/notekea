package app.notekea.feature.templates.presentation

import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.templates.TemplateSettings

data class TemplatePickerState(
    val isOpen: Boolean = false,
    val target: TemplateTarget = TemplateTarget.CurrentNote,
    val query: String = "",
    val rows: List<TemplatePickerRow> = emptyList(),
    val selectedIndex: Int = 0,
    val folder: String = TemplateSettings.DEFAULT_FOLDER,
    val hasFolder: Boolean = true,
    val hasTemplates: Boolean = false,
    val isCreating: Boolean = false,
    val error: NotesError? = null
)
