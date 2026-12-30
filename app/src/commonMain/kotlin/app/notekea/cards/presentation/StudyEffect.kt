package app.notekea.cards.presentation

import app.notekea.core.notes.domain.RelativePath

sealed interface StudyEffect {
    data class OpenNote(val path: RelativePath, val line: Int) : StudyEffect

    data class NoteRewritten(val path: RelativePath) : StudyEffect
}
