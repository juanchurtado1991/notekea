package app.notekea.feature.cards.presentation

import app.notekea.core.common.files.RelativePath

sealed interface StudyEffect {
    data class OpenNote(val path: RelativePath, val line: Int) : StudyEffect

    data class NoteRewritten(val path: RelativePath) : StudyEffect
}
