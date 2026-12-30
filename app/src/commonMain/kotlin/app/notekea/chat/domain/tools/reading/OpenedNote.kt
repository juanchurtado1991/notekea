package app.notekea.chat.domain.tools.reading

import app.notekea.chat.domain.writing.ReadNote
import app.notekea.core.notes.domain.NoteEntry

internal data class OpenedNote(
    val note: NoteEntry,
    val shown: String,
    val read: ReadNote
)
