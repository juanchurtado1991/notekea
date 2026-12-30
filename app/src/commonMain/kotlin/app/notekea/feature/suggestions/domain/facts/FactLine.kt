package app.notekea.feature.suggestions.domain.facts

import app.notekea.core.common.files.RelativePath

data class FactLine(
    val source: RelativePath,
    val target: RelativePath,
    val line: String,
    val place: IntRange,
    val excerpt: String
)
