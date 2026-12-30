package app.notekea.feature.chat.domain.model

import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ModelQuestion
import app.notekea.feature.chat.domain.frame.FramePrompts

internal object YesNoMarks {
    const val REPLY_TOKENS = 40

    const val MARK_TOKENS = 10

    suspend fun of(
        llmEngine: LlmEngine,
        modelJson: ModelJson,
        instructions: String,
        question: String,
        ids: List<String>
    ): Map<String, String>? {
        val keys = ids.map { "\"$it\"" }
        val mark = "{\"enum\":[\"${FramePrompts.YES}\",\"${FramePrompts.NO}\"]}"

        return ModelQuestion.fieldsOf(
            llmEngine,
            modelJson,
            listOf(ChatMessage(ChatRole.SYSTEM, instructions), ChatMessage(ChatRole.USER, question)),
            REPLY_TOKENS + MARK_TOKENS * ids.size,
            "{\"type\":\"object\",\"properties\":{" +
                keys.joinToString(",") { "$it:$mark" } +
                "},\"required\":[${keys.joinToString(",")}]}"
        )
    }
}
