package app.notekea.tree.presentation.model

import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath

data class RenameDraft(
    val path: RelativePath,
    val text: String,
    val error: NotesError? = null
)
