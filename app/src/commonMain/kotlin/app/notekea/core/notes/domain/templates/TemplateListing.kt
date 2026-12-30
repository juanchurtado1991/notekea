package app.notekea.core.notes.domain.templates

import app.notekea.core.notes.domain.RelativePath

sealed interface TemplateListing {
    data object NoFolder : TemplateListing

    data class Found(val templates: List<RelativePath>) : TemplateListing
}
