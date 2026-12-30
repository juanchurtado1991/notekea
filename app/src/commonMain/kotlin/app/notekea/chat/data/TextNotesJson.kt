package app.notekea.chat.data

import com.ghost.serialization.annotations.GhostSerialization

@GhostSerialization
data class TextNotesJson(val notes: List<TextNoteJson> = emptyList())
