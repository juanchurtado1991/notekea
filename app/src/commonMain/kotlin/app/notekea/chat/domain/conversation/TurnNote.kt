package app.notekea.chat.domain.conversation

/** A note a turn worked on, by its [path] without extension; one it [isMade] itself is told to the model by its name. */
data class TurnNote(val path: String, val isMade: Boolean = false)
