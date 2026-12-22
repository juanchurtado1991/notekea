package app.notekea.editor.presentation.noteinfo

import app.notekea.core.domain.time.LocalMoment
import app.notekea.editor.domain.NoteStats

/**
 * The side panel's Note info: [stats] is null until first counted; file times are null where the file system does not
 * say.
 */
data class NoteInfo(
    val stats: NoteStats? = null,
    val createdAt: LocalMoment? = null,
    val modifiedAt: LocalMoment? = null
)
