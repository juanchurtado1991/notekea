package app.notekea.chat.data

import com.ghost.serialization.annotations.GhostSerialization

@GhostSerialization
data class TextNoteJson(
    val title: String = "",
    val text: String = ""
)
