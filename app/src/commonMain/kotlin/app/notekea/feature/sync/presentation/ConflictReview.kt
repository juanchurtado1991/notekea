package app.notekea.feature.sync.presentation

import app.notekea.core.common.files.RelativePath

data class ConflictReview(
    val note: RelativePath,
    val mine: String,
    val theirs: String
)
