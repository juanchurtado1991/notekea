package app.notekea.feature.templates.presentation

import app.notekea.core.common.files.RelativePath

sealed interface TemplateTarget {
    data object CurrentNote : TemplateTarget

    data class NewNote(val folder: RelativePath) : TemplateTarget
}
