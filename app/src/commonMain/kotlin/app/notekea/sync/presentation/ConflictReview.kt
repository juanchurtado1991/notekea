package app.notekea.sync.presentation

import app.notekea.core.notes.domain.RelativePath

data class ConflictReview(
    val note: RelativePath,
    val mine: String,
    val theirs: String
)
