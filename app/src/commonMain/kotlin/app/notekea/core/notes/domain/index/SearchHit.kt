package app.notekea.core.notes.domain.index

import app.notekea.core.notes.domain.RelativePath

data class SearchHit(
    val note: RelativePath,
    val index: Int,
    val headingPath: List<String>,
    val range: IntRange,
    val score: Float,
    val hasWords: Boolean = false,
    val closeness: Float = 0f
)
