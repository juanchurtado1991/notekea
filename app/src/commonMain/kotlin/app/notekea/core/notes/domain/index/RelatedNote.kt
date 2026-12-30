package app.notekea.core.notes.domain.index

import app.notekea.core.common.files.RelativePath

data class RelatedNote(
    val path: RelativePath,
    val score: Float,
    val snippet: PassageSnippet
)
