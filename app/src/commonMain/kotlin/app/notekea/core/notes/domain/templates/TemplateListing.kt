package app.notekea.core.notes.domain.templates

import app.notekea.core.notes.domain.RelativePath

sealed interface TemplateListing {
    /** The picker offers to create it. */
    data object NoFolder : TemplateListing

    /** In natural order, subfolders included; empty when there are none yet. */
    data class Found(val templates: List<RelativePath>) : TemplateListing
}
