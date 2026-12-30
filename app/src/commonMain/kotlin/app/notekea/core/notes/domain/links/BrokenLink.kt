package app.notekea.core.notes.domain.links

import app.notekea.core.notes.domain.RelativePath

data class BrokenLink(
    val source: RelativePath,
    val target: String,
    val place: IntRange
)
