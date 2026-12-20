package app.notekea.editor.presentation.noteinfo

import app.notekea.core.domain.AppDispatchers
import app.notekea.editor.domain.GetNoteStatsUseCase
import app.notekea.editor.domain.NoteTimesReader

/**
 * What the editor needs for Note info: what the note holds, counted away from the UI thread ([dispatchers]), and when
 * its file was created and modified; given together so its constructor stays short.
 */
class NoteInfoTools(
    val getNoteStats: GetNoteStatsUseCase,
    val noteTimesReader: NoteTimesReader,
    val dispatchers: AppDispatchers
)
