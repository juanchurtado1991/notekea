package app.notekea.feature.chat.domain.actions

import app.notekea.core.common.files.RelativePath

data class NearbyNotes(
    val properties: List<String>,
    val lacking: List<String> = emptyList(),
    val notes: List<RelativePath> = emptyList()
)
