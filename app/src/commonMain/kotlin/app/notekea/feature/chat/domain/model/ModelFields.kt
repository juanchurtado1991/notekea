package app.notekea.feature.chat.domain.model

import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ModelQuestion

internal suspend fun ModelQuestion.fieldsOf(
    llmEngine: LlmEngine,
    modelJson: ModelJson,
    messages: List<ChatMessage>,
    maxTokens: Int,
    schema: String
): Map<String, String>? {
    val json = jsonOf(
        llmEngine,
        messages,
        maxTokens,
        schema
    ) ?: return null

    return modelJson.fields(json)
}
