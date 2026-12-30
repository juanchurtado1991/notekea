package app.notekea.clips.domain

import app.notekea.core.notes.domain.RelativePath

internal data class SourceNote(
    val path: RelativePath,
    val text: String,
    val source: String
)
