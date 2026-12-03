package app.notekea.cards.data

import com.ghost.serialization.annotations.GhostSerialization

/** One card the model writes, with what it is about. */
@GhostSerialization
data class CardDto(
    val question: String = "",
    val answer: String = "",
    val subject: String = ""
)
