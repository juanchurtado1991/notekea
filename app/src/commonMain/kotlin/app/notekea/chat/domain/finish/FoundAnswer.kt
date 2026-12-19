package app.notekea.chat.domain.finish

import app.notekea.core.llm.domain.LlmError

/**
 * An answer written from what a turn found, and how much of the task that [held]; null when it was not asked. The
 * model's [failure] when it failed to write one and nothing else could stand for it.
 */
internal data class FoundAnswer(
    val text: String,
    val held: Held? = null,
    val failure: LlmError? = null
)
