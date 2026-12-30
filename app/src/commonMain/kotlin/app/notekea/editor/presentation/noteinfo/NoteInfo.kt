package app.notekea.editor.presentation.noteinfo

import app.notekea.core.domain.time.LocalMoment
import app.notekea.editor.domain.NoteStats

data class NoteInfo(
    val stats: NoteStats? = null,
    val createdAt: LocalMoment? = null,
    val modifiedAt: LocalMoment? = null
)
