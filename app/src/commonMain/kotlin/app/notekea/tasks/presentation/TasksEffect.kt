package app.notekea.tasks.presentation

import app.notekea.core.notes.domain.RelativePath

sealed interface TasksEffect {
    data class OpenNote(val path: RelativePath, val range: IntRange) : TasksEffect

    data class NoteRewritten(val path: RelativePath) : TasksEffect
}
