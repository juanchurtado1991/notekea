package app.notekea.cards.data

import com.ghost.serialization.annotations.GhostSerialization

/** One card the model writes, with the number of the note's line it is from, what it is about and whether it lasts. */
@GhostSerialization
data class CardDto(
    val question: String = "",
    val answer: String = "",
    val line: Int = 0,
    val subject: String = "",
    val lasting: String = ""
)
