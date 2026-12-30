package app.notekea.chat.data

import com.ghost.serialization.annotations.GhostSerialization

/** A change of a proposal as the history keeps it; its kind by name. */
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
