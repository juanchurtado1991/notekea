package app.notekea.feature.query.presentation.model

import app.notekea.core.common.files.RelativePath

sealed interface QueryEffect {
    data class OpenNote(val path: RelativePath) : QueryEffect

    data class NoteRewritten(val path: RelativePath) : QueryEffect

    data object OpenModelSettings : QueryEffect
}
