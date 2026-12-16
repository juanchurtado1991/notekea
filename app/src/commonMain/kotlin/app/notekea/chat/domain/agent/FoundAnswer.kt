package app.notekea.chat.domain.agent

/** An answer written from what a turn found, and how much of the task that [held]; null when it was not asked. */
internal data class FoundAnswer(
    val text: String,
    val held: Held? = null
)
