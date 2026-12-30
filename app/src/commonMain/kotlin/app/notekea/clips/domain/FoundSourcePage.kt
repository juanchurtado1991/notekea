package app.notekea.clips.domain

import app.notekea.core.notes.domain.RelativePath

data class FoundSourcePage(
    val url: String,
    val about: String,
    val section: RelativePath
)
