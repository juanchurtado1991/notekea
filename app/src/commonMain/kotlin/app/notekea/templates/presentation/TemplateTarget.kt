package app.notekea.templates.presentation

import app.notekea.core.notes.domain.RelativePath

sealed interface TemplateTarget {
    data object CurrentNote : TemplateTarget

    data class NewNote(val folder: RelativePath) : TemplateTarget
}
