package app.notekea.feature.chat.data

import com.ghost.serialization.annotations.GhostSerialization

@GhostSerialization
data class StoredChosen(
    val option: String,
    val note: String,
    val line: String? = null,
    val section: String = "",
    val item: String? = null
)
