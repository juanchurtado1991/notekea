package app.notekea.chat.data

import com.ghost.serialization.annotations.GhostSerialization

/** A web page an answer read, as the history keeps it: its [address] and its [title]. */
@GhostSerialization
data class ReadPageDto(
    val address: String,
    val title: String = ""
)
