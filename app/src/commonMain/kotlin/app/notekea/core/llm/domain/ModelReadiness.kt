package app.notekea.core.llm.domain

/** Whether the chat model can answer now, as the chat, Ask about Settings and Kanban show it. */
enum class ModelReadiness {
    CHECKING,
    READY,

    /** No chat model is downloaded and chosen: Settings → AI model has one. */
    NO_MODEL,

    /** The model chosen needs more memory than this computer has. */
    NOT_ENOUGH_MEMORY,

    /** The model or its native library failed to load. */
    FAILED;

    /** Whether a question can be written: the model answers, or is still being checked. */
    val canAsk: Boolean get() = this == READY || this == CHECKING

    companion object {
        /** What [error], the model's, says of whether it can answer. */
        fun of(error: LlmError): ModelReadiness = when (error) {
            LlmError.NoModel -> NO_MODEL
            LlmError.NotEnoughMemory -> NOT_ENOUGH_MEMORY
            LlmError.EngineFailed -> FAILED
        }
    }
}
