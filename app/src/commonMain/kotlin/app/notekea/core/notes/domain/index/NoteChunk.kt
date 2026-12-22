package app.notekea.core.notes.domain.index

import app.notekea.core.notes.domain.RelativePath

/**
 * [range] is in the note's body; [text] is exactly that part, so a citation can be checked word for word; [tokens] as
 * [TokenEstimate] counts it.
 */
data class NoteChunk(
    val note: RelativePath,
    val index: Int,
    val headingPath: List<String>,
    val range: IntRange,
    val text: String,
    val tokens: Int
)
