package app.notekea.chat.domain.model

import app.notekea.chat.domain.frame.FramePrompts
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ModelQuestion

/** One question about many things, each marked yes or no by its id. */
internal object YesNoMarks {
    /** What the reply takes, for the room it is left. */
    const val REPLY_TOKENS = 40

    /** What each mark takes in it. */
    const val MARK_TOKENS = 10

    /** The mark of each of [ids] the model gives, asked [question] by [instructions]; null when it is not read. */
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
