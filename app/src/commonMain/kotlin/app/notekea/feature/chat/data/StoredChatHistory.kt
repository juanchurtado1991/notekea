package app.notekea.feature.chat.data

import com.ghost.serialization.annotations.GhostSerialization

@GhostSerialization
data class StoredChatHistory(
    // 2 since a turn holds its items.
    val version: Int = 2,
    val turns: List<StoredChatTurn> = emptyList(),
    val summary: String? = null,
    val compacted: Int = 0
)
