package app.notekea.feature.chat.data

import com.ghost.serialization.annotations.GhostSerialization

@GhostSerialization
data class StoredTaskPart(
    val message: String? = null,
    val question: String = "",
    val answer: String = "",
    val options: List<String> = emptyList(),
    val chosen: StoredChosen? = null,
    val pages: List<String> = emptyList(),
    val offered: List<StoredChosen> = emptyList(),
    val pasted: List<String>? = null
)
