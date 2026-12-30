package app.notekea.feature.editor.presentation.model

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.NotesError

data class ChartPick(val charts: List<RelativePath>, val error: NotesError? = null)
