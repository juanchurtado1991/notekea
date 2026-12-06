package app.notekea.suggestions.domain

import app.notekea.core.notes.domain.RelativePath

/** The [line] of [source], at [place] in its body, that tells something of [target]. */
data class FactLine(
    val source: RelativePath,
    val target: RelativePath,
    val line: String,
    val place: IntRange
)
