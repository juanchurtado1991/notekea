package app.notekea.feature.chat.data

import com.ghost.serialization.annotations.GhostSerialization

@GhostSerialization
data class StoredAnswerSource(
    val number: Int,
    val note: String,
    val first: Int,
    val last: Int,
    val text: String,
    val headingPath: List<String> = emptyList()
)
