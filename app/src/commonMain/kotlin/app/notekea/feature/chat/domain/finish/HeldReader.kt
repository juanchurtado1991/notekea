package app.notekea.feature.chat.domain.finish

import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ModelQuestion
import app.notekea.feature.chat.domain.model.ModelJson
import app.notekea.feature.chat.domain.model.fieldsOf
import app.notekea.feature.chat.domain.prompt.FoundAnswerPrompt
import app.notekea.feature.chat.domain.prompt.ToldPrompt

/** Ask the model, never judge by wording: "Lo siento, no encuentro…" reads like an answer. */
internal class HeldReader(private val llmEngine: LlmEngine, private val modelJson: ModelJson) {
    private val answerNames = AnswerNames(llmEngine, modelJson)

    suspend fun of(
        task: String,
        found: List<String>,
        conclusion: String = "",
        isMeantRead: Boolean = false,
        isUnchanged: Boolean = false
    ): Held? {
        val said = saidIn(
            FoundAnswerPrompt.HOLDS,
            FoundAnswerPrompt.held(task, found, conclusion),
            FoundAnswerPrompt.HELD_SCHEMA
        )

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

    private suspend fun isTold(task: String, answer: String, isUnchanged: Boolean): Boolean =
        saidIn(ToldPrompt.TOLD, ToldPrompt.of(task, answer, isUnchanged), ToldPrompt.SCHEMA) == YES

    private suspend fun saidIn(field: String, messages: List<ChatMessage>, schema: String): String? = ModelQuestion
        .fieldsOf(llmEngine, modelJson, messages, MAX_TOKENS, schema)
        ?.get(field)

    private companion object {
        const val MAX_TOKENS = 16
        const val YES = "yes"
    }
}
