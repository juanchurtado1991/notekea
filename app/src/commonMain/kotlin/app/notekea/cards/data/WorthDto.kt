package app.notekea.cards.data

import com.ghost.serialization.annotations.GhostSerialization

@GhostSerialization
data class WorthDto(
    val language: String = "",
    val lines: List<Int> = emptyList()
)
