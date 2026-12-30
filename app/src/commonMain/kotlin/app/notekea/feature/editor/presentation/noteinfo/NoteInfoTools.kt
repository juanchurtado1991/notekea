package app.notekea.feature.editor.presentation.noteinfo

import app.notekea.core.common.AppDispatchers
import app.notekea.feature.editor.domain.note.GetNoteStatsUseCase
import app.notekea.feature.editor.domain.note.NoteTimesReader

class NoteInfoTools(
    val getNoteStats: GetNoteStatsUseCase,
    val noteTimesReader: NoteTimesReader,
    val dispatchers: AppDispatchers
)
