package app.notekea.chat.data

import com.ghost.serialization.annotations.GhostSerialization

@GhostSerialization
data class StoredReadPage(
    val address: String,
    val title: String = ""
)
