package app.notekea.cards.data

import com.ghost.serialization.annotations.GhostSerialization

@GhostSerialization
data class WorthJson(
    val language: String = "",
    val lines: List<Int> = emptyList()
)
