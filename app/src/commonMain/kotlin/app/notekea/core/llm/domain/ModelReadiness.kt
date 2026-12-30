package app.notekea.core.llm.domain

enum class ModelReadiness {
    CHECKING,
    READY,

    NO_MODEL,

    NOT_ENOUGH_MEMORY,

    MODEL_TOO_LARGE,

    FAILED;

    val canAsk: Boolean get() = this == READY || this == CHECKING

    companion object {
        fun of(error: LlmError): ModelReadiness = when (error) {
            LlmError.NoModel -> NO_MODEL
            LlmError.NotEnoughMemory -> NOT_ENOUGH_MEMORY
            LlmError.ModelTooLarge -> MODEL_TOO_LARGE
            LlmError.EngineFailed -> FAILED
        }
    }
}
