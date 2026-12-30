package app.notekea.core.llm.domain

sealed interface LlmError {
    data object NoModel : LlmError

    data object NotEnoughMemory : LlmError

    /** The model in use no longer fits, and a smaller one does. */
    data object ModelTooLarge : LlmError

    data object EngineFailed : LlmError
}
