package app.notekea.cards.data

import com.ghost.serialization.annotations.GhostSerialization

@GhostSerialization
data class CardDto(
    val question: String = "",
    val answer: String = "",
    val subject: String = ""
)
