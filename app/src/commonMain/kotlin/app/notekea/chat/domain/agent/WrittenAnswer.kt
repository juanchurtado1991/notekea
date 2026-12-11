package app.notekea.chat.domain.agent

/** An answer as [AgentFinalAnswer.written] writes it, and whether what was found answers all the task asks. */
internal data class WrittenAnswer(
    val text: String,
    val isWhole: Boolean = false
)
