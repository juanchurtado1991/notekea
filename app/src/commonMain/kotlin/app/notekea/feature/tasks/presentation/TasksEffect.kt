package app.notekea.feature.tasks.presentation

import app.notekea.core.common.files.RelativePath

sealed interface TasksEffect {
    data class OpenNote(val path: RelativePath, val range: IntRange) : TasksEffect

    data class NoteRewritten(val path: RelativePath) : TasksEffect
}
