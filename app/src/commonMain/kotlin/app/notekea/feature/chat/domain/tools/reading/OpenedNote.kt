package app.notekea.feature.chat.domain.tools.reading

import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.feature.chat.domain.writing.ReadNote

internal data class OpenedNote(
    val note: NoteEntry,
    val shown: String,
    val read: ReadNote
)
