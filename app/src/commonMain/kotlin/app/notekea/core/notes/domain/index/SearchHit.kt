package app.notekea.core.notes.domain.index

import app.notekea.core.notes.domain.RelativePath

/** [score]: higher is closer; only the order means something. */
data class SearchHit(
    val note: RelativePath,
    val index: Int,
    val headingPath: List<String>,
    val range: IntRange,
    val score: Float,
    // Whether the chunk holds every word searched, so a common word alone proves nothing.
    val hasWords: Boolean = false,
    val closeness: Float = 0f
)
