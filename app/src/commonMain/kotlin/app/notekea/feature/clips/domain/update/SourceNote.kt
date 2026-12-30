package app.notekea.feature.clips.domain.update

import app.notekea.core.common.files.RelativePath

internal data class SourceNote(
    val path: RelativePath,
    val text: String,
    val source: String
)
