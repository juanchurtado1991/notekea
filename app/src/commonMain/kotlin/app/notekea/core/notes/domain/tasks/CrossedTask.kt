package app.notekea.core.notes.domain.tasks

import app.notekea.core.notes.domain.NoteEntry

data class CrossedTask(
    val list: NoteEntry,
    val named: NoteEntry,
    val property: String,
    val isDone: Boolean
) {
    val isChecked: Boolean get() = !isDone
}
