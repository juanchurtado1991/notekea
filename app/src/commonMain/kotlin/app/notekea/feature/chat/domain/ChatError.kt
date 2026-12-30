package app.notekea.feature.chat.domain

import app.notekea.core.llm.domain.LlmError

sealed interface ChatError {
    data class Model(val error: LlmError) : ChatError

    data object Search : ChatError

    data object Clip : ChatError
}
