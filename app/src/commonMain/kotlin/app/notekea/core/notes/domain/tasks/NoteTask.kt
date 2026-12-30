package app.notekea.core.notes.domain.tasks

import app.notekea.core.domain.time.CalendarDate

data class NoteTask(
    val stateIndex: Int,
    val endIndex: Int,
    val text: String,
    val isDone: Boolean,
    val heading: String? = null,
    val date: CalendarDate? = null
) {
    val textStart: Int get() = minOf(TaskMarker.textStartOf(stateIndex), endIndex)
}
