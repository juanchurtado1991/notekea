package app.notekea.feature.tree.presentation.model

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.NotesError

data class RenameDraft(
    val path: RelativePath,
    val text: String,
    val error: NotesError? = null
)
