package app.notekea.feature.chat.data

import com.ghost.serialization.annotations.GhostSerialization

@GhostSerialization
data class StoredProposedChange(
    val kind: String,
    val title: String? = null,
    val start: String = "",
    val notes: List<String> = emptyList(),
    val property: String? = null,
    val pages: List<String> = emptyList(),
    val isGiven: Boolean = false,
    val made: List<String> = emptyList()
)
