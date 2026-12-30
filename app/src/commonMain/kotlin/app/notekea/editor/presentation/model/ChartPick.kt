package app.notekea.editor.presentation.model

import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath

data class ChartPick(val charts: List<RelativePath>, val error: NotesError? = null)
