package app.notekea.chat.domain.tools.reading

import app.notekea.chat.domain.writing.ReadNote
import app.notekea.core.notes.domain.NoteEntry

/** A note a tool opened by its name: the [note], its name as [shown], and its text with what it attaches. */
internal data class OpenedNote(
    val note: NoteEntry,
    val shown: String,
    val read: ReadNote
)
