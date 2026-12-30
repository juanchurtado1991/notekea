package app.notekea.graph.presentation.model

import app.notekea.core.notes.domain.RelativePath

sealed interface GraphEffect {
    data class OpenNote(val path: RelativePath) : GraphEffect

    data class NoteRewritten(val path: RelativePath) : GraphEffect
}
