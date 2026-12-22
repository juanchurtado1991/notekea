package app.notekea.core.llm.domain

enum class ModelReadiness {
    CHECKING,
    READY,

    NO_MODEL,

    NOT_ENOUGH_MEMORY,

    FAILED;

    /** The model answers, or is still being checked. */
    val canAsk: Boolean get() = this == READY || this == CHECKING

    companion object {
        fun of(error: LlmError): ModelReadiness = when (error) {
            LlmError.NoModel -> NO_MODEL
            LlmError.NotEnoughMemory -> NOT_ENOUGH_MEMORY
            LlmError.EngineFailed -> FAILED
        }
    }
}
