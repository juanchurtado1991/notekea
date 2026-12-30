package app.notekea.core.notes.domain.index

import app.notekea.core.common.files.RelativePath

/** text is exactly the body part at range, so citations can be checked word for word. */
data class NoteChunk(
    val note: RelativePath,
    val index: Int,
    val headingPath: List<String>,
    val range: IntRange,
    val text: String,
    val tokens: Int
)
