package app.notekea.clips.domain

import app.notekea.core.notes.domain.RelativePath

internal data class SourceSection(
    val folder: RelativePath,
    val notes: List<SourceNote>,
    val index: SourceNote?,
    val names: Set<String> = emptySet()
)
