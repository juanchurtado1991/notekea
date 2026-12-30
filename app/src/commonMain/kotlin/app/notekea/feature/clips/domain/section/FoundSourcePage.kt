package app.notekea.feature.clips.domain.section

import app.notekea.core.common.files.RelativePath

data class FoundSourcePage(
    val url: String,
    val about: String,
    val section: RelativePath
)
