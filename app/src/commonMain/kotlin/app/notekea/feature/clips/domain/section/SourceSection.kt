package app.notekea.feature.clips.domain.section

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.clips.domain.update.SourceNote

internal data class SourceSection(
    val folder: RelativePath,
    val notes: List<SourceNote>,
    val index: SourceNote?,
    val names: Set<String> = emptySet()
)
