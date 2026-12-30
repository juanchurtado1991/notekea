package app.notekea.editor.presentation.noteinfo

import app.notekea.core.domain.AppDispatchers
import app.notekea.editor.domain.GetNoteStatsUseCase
import app.notekea.editor.domain.NoteTimesReader

class NoteInfoTools(
    val getNoteStats: GetNoteStatsUseCase,
    val noteTimesReader: NoteTimesReader,
    val dispatchers: AppDispatchers
)
