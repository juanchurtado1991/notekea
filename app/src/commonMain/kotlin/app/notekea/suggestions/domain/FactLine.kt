package app.notekea.suggestions.domain

import app.notekea.core.notes.domain.RelativePath

data class FactLine(
    val source: RelativePath,
    val target: RelativePath,
    val line: String,
    val place: IntRange,
    val excerpt: String
)
