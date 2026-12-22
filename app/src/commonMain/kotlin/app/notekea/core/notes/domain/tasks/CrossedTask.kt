package app.notekea.core.notes.domain.tasks

import app.notekea.core.notes.domain.NoteEntry

/**
 * A task of [list] that is about the note [named] and [isDone] unlike it: [property], the note's one checkbox property,
 * says the opposite.
 */
data class CrossedTask(
    val list: NoteEntry,
    val named: NoteEntry,
    val property: String,
    val isDone: Boolean
) {
    /** What [property] says. */
    val isChecked: Boolean get() = !isDone
}
