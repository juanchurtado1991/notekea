package app.notekea.core.llm.domain

sealed interface LlmError {
    data object NoModel : LlmError

    data object NotEnoughMemory : LlmError

    data object EngineFailed : LlmError
}
