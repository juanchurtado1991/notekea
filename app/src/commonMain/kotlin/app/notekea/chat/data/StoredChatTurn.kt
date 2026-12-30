package app.notekea.chat.data

import com.ghost.serialization.annotations.GhostSerialization

@GhostSerialization
data class StoredChatTurn(
    val question: String,
    val scope: String? = null,
    val scopeName: String? = null,
    val outcome: String? = null,
    val answer: String = "",
    val sources: List<StoredAnswerSource> = emptyList(),
    val items: List<StoredTurnItem> = emptyList(),
    val feedback: String? = null,
    val expected: String? = null,
    val asked: StoredTurnAsked? = null
)
