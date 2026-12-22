package app.notekea.chat.data

import com.ghost.serialization.annotations.GhostSerialization

@GhostSerialization
data class ReadPageDto(
    val address: String,
    val title: String = ""
)
