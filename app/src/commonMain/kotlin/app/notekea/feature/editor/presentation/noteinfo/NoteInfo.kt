package app.notekea.feature.editor.presentation.noteinfo

import app.notekea.core.common.time.LocalMoment
import app.notekea.feature.editor.domain.note.NoteStats

data class NoteInfo(
    val stats: NoteStats? = null,
    val createdAt: LocalMoment? = null,
    val modifiedAt: LocalMoment? = null
)
