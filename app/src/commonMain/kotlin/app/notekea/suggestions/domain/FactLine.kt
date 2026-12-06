package app.notekea.suggestions.domain

import app.notekea.core.notes.domain.RelativePath

/** The [line] of [source], at [place] in its body, that tells something of [target], whose [excerpt] says it too. */
data class FactLine(
    val source: RelativePath,
    val target: RelativePath,
    val line: String,
    val place: IntRange,
    val excerpt: String
)
