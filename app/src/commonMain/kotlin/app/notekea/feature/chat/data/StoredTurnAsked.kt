package app.notekea.feature.chat.data

import com.ghost.serialization.annotations.GhostSerialization

@GhostSerialization
data class StoredTurnAsked(
    val said: String,
    val kept: String? = null,
    val pages: List<String> = emptyList(),
    val after: List<StoredTaskPart> = emptyList(),
    val options: List<String> = emptyList(),
    val choices: List<StoredChosen> = emptyList(),
    val remembered: String? = null,
    val pasted: List<String>? = null
)
