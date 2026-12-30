package app.notekea.core.notes.domain.index

import app.notekea.core.notes.domain.RelativePath

data class RelatedNote(
    val path: RelativePath,
    val score: Float,
    val snippet: PassageSnippet
)
