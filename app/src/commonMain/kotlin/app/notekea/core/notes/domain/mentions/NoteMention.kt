package app.notekea.core.notes.domain.mentions

import app.notekea.core.notes.domain.RelativePath

/**
 * [range] is the first mention in its body; [passage] is its line as plain text, shortened around the mention at
 * [highlight].
 */
data class NoteMention(
    val source: RelativePath,
    val range: IntRange,
    val count: Int,
    val passage: String,
    val highlight: IntRange
)
