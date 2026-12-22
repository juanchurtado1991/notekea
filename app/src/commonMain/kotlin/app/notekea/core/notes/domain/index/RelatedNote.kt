package app.notekea.core.notes.domain.index

import app.notekea.core.notes.domain.RelativePath

/** [score] is how close it is. */
data class RelatedNote(
    val path: RelativePath,
    val score: Float,
    val snippet: PassageSnippet
)
