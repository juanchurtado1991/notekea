package app.notekea.feature.chat.domain.finish

import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ModelQuestion
import app.notekea.feature.chat.domain.prompt.FoundAnswerPrompt
import app.notekea.feature.chat.domain.prompt.ToldPrompt

/** Ask the model, never judge by wording: "Lo siento, no encuentro…" reads like an answer. */
internal class HeldReader(private val llmEngine: LlmEngine) {
    private val answerNames = AnswerNames(llmEngine)

    suspend fun of(
        task: String,
        found: List<String>,
        conclusion: String = "",
        isMeantRead: Boolean = false,
        isUnchanged: Boolean = false
    ): Held? {
        val reply = replyOf(FoundAnswerPrompt.held(task, found, conclusion), FoundAnswerPrompt.HELD_SCHEMA)

        val said = HOLDS.find(reply)?.groupValues?.last()
        val held = Held.entries.firstOrNull { it.written == said }

        val isDenied =
            held == Held.NOTHING &&
                conclusion.isNotBlank() &&
                answerNames.isBacked(task, conclusion, found + task)

        return when {
            !isDenied -> held
            isTold(task, conclusion, isUnchanged) -> Held.ALL
            isMeantRead && !isUnchanged -> Held.PART
            else -> held
        }
    }

    private suspend fun isTold(task: String, answer: String, isUnchanged: Boolean): Boolean {
        val reply = replyOf(ToldPrompt.of(task, answer, isUnchanged), ToldPrompt.SCHEMA)

        return TOLD.find(input = reply)?.groupValues?.last() == "yes"
    }

    private suspend fun replyOf(messages: List<ChatMessage>, schema: String): String = ModelQuestion
        .jsonOf(llmEngine, messages, MAX_TOKENS, schema)
        .orEmpty()

    private companion object {
        const val MAX_TOKENS = 16
        val HOLDS = Regex("\"${FoundAnswerPrompt.HOLDS}\"\\s*:\\s*\"(\\w+)\"")
        val TOLD = Regex("\"${ToldPrompt.TOLD}\"\\s*:\\s*\"(\\w+)\"")
    }
}
