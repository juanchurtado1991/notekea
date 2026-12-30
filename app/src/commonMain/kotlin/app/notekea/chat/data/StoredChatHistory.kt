package app.notekea.chat.data

import com.ghost.serialization.annotations.GhostSerialization

@GhostSerialization
data class StoredChatHistory(
    val version: Int = 2,
    val turns: List<StoredChatTurn> = emptyList(),
    val summary: String? = null,
    val compacted: Int = 0
)
