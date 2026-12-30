package app.notekea.feature.suggestions.domain

import app.notekea.core.notes.domain.links.NoteRewrite

sealed interface TasksMove {
    data class Moved(val notes: List<NoteRewrite>) : TasksMove

    data object NoToday : TasksMove

    data object Unmoved : TasksMove
}
