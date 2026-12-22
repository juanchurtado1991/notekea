package app.notekea.query.presentation.model

import app.notekea.core.notes.domain.RelativePath

sealed interface QueryEffect {
    data class OpenNote(val path: RelativePath) : QueryEffect

    /** The note at [path] was written from a query over [original]: an editor that has it open takes the new text. */
    data class NoteRewritten(
        val path: RelativePath,
        val original: String
    ) : QueryEffect

    /** Opens the AI model settings, to choose a model that can describe. */
    data object OpenModelSettings : QueryEffect
}
