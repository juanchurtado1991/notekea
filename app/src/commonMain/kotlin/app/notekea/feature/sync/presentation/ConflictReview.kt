package app.notekea.feature.sync.presentation

import app.notekea.core.common.files.RelativePath

/** [isKeptHere] when our version was never shared, so keeping it as the note shares it. */
data class ConflictReview(
    val note: RelativePath,
    val mine: String,
    val theirs: String,
    val isKeptHere: Boolean = false
)
