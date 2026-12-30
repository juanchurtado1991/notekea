package app.notekea.feature.graph.presentation.model

import app.notekea.core.common.files.RelativePath

sealed interface GraphEffect {
    data class OpenNote(val path: RelativePath) : GraphEffect

    data class NoteRewritten(val path: RelativePath) : GraphEffect
}
