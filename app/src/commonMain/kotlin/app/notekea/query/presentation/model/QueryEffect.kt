package app.notekea.query.presentation.model

import app.notekea.core.notes.domain.RelativePath

sealed interface QueryEffect {
    data class OpenNote(val path: RelativePath) : QueryEffect

    /** The note at [path] was written from a query: an editor that has it open takes the new text. */
    data class NoteRewritten(val path: RelativePath) : QueryEffect

    /** Opens the AI model settings, to choose a model that can describe. */
    data object OpenModelSettings : QueryEffect
}
