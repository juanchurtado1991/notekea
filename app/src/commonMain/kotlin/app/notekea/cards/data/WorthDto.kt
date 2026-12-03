package app.notekea.cards.data

import com.ghost.serialization.annotations.GhostSerialization

/** The lines the model finds worth a card, as it writes them. */
@GhostSerialization
data class WorthDto(
    val language: String = "",
    val lines: List<Int> = emptyList()
)
