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

    return modelJson.fields(json) ?: modelJson.fields(json + OBJECT_END)?.takeIf { fields ->
        fields.keys.containsAll(
            modelJson
                .fields(schema)
                ?.get(REQUIRED)
                ?.lines()
                .orEmpty()
        )
    }
}

// The model may stop, or fill its tokens with spaces, before the last brace: what was asked is all there then.
private const val OBJECT_END = "}"
private const val REQUIRED = "required"
