package app.notekea.chat.domain.finish

import app.notekea.chat.domain.model.ModelQuestion
import app.notekea.chat.domain.prompt.FoundAnswerPrompt
import app.notekea.chat.domain.prompt.ToldPrompt
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.LlmEngine

/**
 * How much of what a task asks is in what was found, asked of the model: never read from how an answer is worded,
 * as "Lo siento, no encuentro…" reads like an answer.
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
        // would be thrown away and the web offered in its place. One that names what nothing found writes is made up,
        // however well it answers.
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

    private suspend fun replyOf(messages: List<ChatMessage>, schema: String): String = ModelQuestion
        .jsonOf(llmEngine = llmEngine, messages = messages, maxTokens = MAX_TOKENS, schema = schema)
        .orEmpty()

    private companion object {
        const val MAX_TOKENS = 16
        val HOLDS = Regex(pattern = "\"${FoundAnswerPrompt.HOLDS}\"\\s*:\\s*\"(\\w+)\"")
        val TOLD = Regex(pattern = "\"${ToldPrompt.TOLD}\"\\s*:\\s*\"(\\w+)\"")
    }
}
