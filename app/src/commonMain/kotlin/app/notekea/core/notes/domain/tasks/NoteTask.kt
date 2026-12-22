package app.notekea.core.notes.domain.tasks

import app.notekea.core.domain.time.CalendarDate

/** [stateIndex] is the character between the brackets and [endIndex] the end of its line, both in the body. */
data class NoteTask(
    val stateIndex: Int,
    val endIndex: Int,
    val text: String,
    val isDone: Boolean,
    val heading: String? = null,
    val date: CalendarDate? = null
) {
    /** After its box; the line's end for a task with no text. */
    val textStart: Int get() = minOf(TaskMarker.textStartOf(stateIndex), endIndex)
}
