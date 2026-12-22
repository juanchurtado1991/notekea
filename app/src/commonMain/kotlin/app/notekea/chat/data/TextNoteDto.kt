package app.notekea.chat.data

import com.ghost.serialization.annotations.GhostSerialization

@GhostSerialization
data class TextNoteDto(
    val title: String = "",
    val text: String = ""
)
