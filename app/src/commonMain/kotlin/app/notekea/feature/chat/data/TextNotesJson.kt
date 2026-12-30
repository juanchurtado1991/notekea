package app.notekea.feature.chat.data

import com.ghost.serialization.annotations.GhostSerialization

@GhostSerialization
data class TextNotesJson(val notes: List<TextNoteJson> = emptyList())
