package app.notekea.core.notes.domain.mentions

import app.notekea.core.common.files.RelativePath

data class NoteMention(
    val source: RelativePath,
    val range: IntRange,
    val count: Int,
    val passage: String,
    val highlight: IntRange
)
