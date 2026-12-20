package app.notekea.chat.domain.model

import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ModelQuestion

/** The fields of [ModelQuestion.jsonOf]'s reply; null when the model failed or wrote no object [modelJson] reads. */
internal suspend fun ModelQuestion.fieldsOf(
    llmEngine: LlmEngine,
    modelJson: ModelJson,
    messages: List<ChatMessage>,
    maxTokens: Int,
    schema: String
): Map<String, String>? {
    val json = jsonOf(
        llmEngine = llmEngine,
        messages = messages,
        maxTokens = maxTokens,
        schema = schema
    ) ?: return null

    return modelJson.fields(json = json)
}
