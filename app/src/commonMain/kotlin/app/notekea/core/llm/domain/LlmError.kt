package app.notekea.core.llm.domain

sealed interface LlmError {
    /** None was downloaded, or the chosen one is gone. */
    data object NoModel : LlmError

    data object NotEnoughMemory : LlmError

    data object EngineFailed : LlmError
}
