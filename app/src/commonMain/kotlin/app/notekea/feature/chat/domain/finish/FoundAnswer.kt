package app.notekea.feature.chat.domain.finish

import app.notekea.core.llm.domain.LlmError

internal data class FoundAnswer(
    val text: String,
    val held: Held? = null,
    val failure: LlmError? = null,
    val isCut: Boolean = false,
    val readInPart: List<String> = emptyList()
)
