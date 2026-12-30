package app.notekea.chat.domain.actions

import app.notekea.core.notes.domain.RelativePath

data class NearbyNotes(
    val properties: List<String>,
    val lacking: List<String> = emptyList(),
    val notes: List<RelativePath> = emptyList()
)
