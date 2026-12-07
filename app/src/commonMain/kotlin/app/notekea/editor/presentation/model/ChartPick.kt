package app.notekea.editor.presentation.model

import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath

/** More › Chart is asking: the vault's [charts] to pick from, and why a new one's name was refused ([error]). */
data class ChartPick(
    val charts: List<RelativePath>,
    val error: NotesError? = null
)
