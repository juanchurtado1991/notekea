package app.notekea.chat.domain.finish

import app.notekea.chat.domain.prompt.FoundAnswerPrompt
import app.notekea.chat.domain.prompt.ToldPrompt
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.LlmException
import app.notekea.core.llm.domain.ReplyText

/**
 * How much of what a task asks is in what was found, asked of the model: never read from how an answer is worded (a
 * "Lo siento, no encuentro…" was taken for an answer, and the web never offered: the web exams, 2026-12-01).
 */
internal class HeldReader(private val llmEngine: LlmEngine) {
    /** How much of [task] is in [found], or backs its [conclusion]; null when the model fails or does not say. */
    suspend fun of(task: String, found: List<String>, conclusion: String = ""): Held? {
        val reply = replyOf(
            messages = FoundAnswerPrompt.held(task = task, found = found, conclusion = conclusion),
            schema = FoundAnswerPrompt.HELD_SCHEMA
        )

        val said = HOLDS.find(input = reply)?.groupValues?.last()
        val held = Held.entries.firstOrNull { it.written == said }

        val isDenied =
            held == Held.NOTHING &&
                conclusion.isNotBlank() &&
                AnswerFacts.isBacked(answer = conclusion, sources = found + task)

        // "No one has a dog, two have cats" is an answer, over many notes that write of no dog: said to be nothing, it
        // was thrown away and the web offered in its place (pool 11, 2026-12-16). One that names what nothing found
        // writes is made up, however well it answers.
        val isAnswer = isDenied && isTold(task = task, answer = conclusion)
        return if (isAnswer) Held.ALL else held
    }

    private suspend fun isTold(task: String, answer: String): Boolean {
        val reply = replyOf(
            messages = ToldPrompt.of(task = task, answer = answer),
            schema = ToldPrompt.SCHEMA
        )

        return TOLD.find(input = reply)?.groupValues?.last() == "yes"
    }

    private suspend fun replyOf(messages: List<ChatMessage>, schema: String): String = try {
        ReplyText.of(
            llmEngine = llmEngine,
            messages = messages,
            options = GenerationOptions(
                maxTokens = MAX_TOKENS,
                temperature = 0f,
                jsonSchema = schema
            )
        )
    } catch (_: LlmException) {
        ""
    }

    private companion object {
        const val MAX_TOKENS = 16
        val HOLDS = Regex(pattern = "\"${FoundAnswerPrompt.HOLDS}\"\\s*:\\s*\"(\\w+)\"")
        val TOLD = Regex(pattern = "\"${ToldPrompt.TOLD}\"\\s*:\\s*\"(\\w+)\"")
    }
}
