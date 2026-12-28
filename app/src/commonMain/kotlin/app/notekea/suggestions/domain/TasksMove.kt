package app.notekea.suggestions.domain

import app.notekea.core.notes.domain.links.NoteRewrite

/** What became of the tasks moved to today's note. */
sealed interface TasksMove {
    /** They are in today's note, and no longer in their own: [notes] are the two as written. */
    data class Moved(val notes: List<NoteRewrite>) : TasksMove

    /** There is no note of today to move them to, as when one that may be it cannot be read for certain. */
    data object NoToday : TasksMove

    /** The notes are as they were. */
    data object Unmoved : TasksMove
}
