package app.notekea.chat.domain.agent

import app.notekea.chat.domain.prompt.FoundAnswerPrompt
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
        val reply = try {
            ReplyText.of(
                llmEngine = llmEngine,
                messages = FoundAnswerPrompt.held(
                    task = task,
                    found = found,
                    conclusion = conclusion
                ),
                options = GenerationOptions(
                    maxTokens = MAX_TOKENS,
                    temperature = 0f,
                    jsonSchema = FoundAnswerPrompt.HELD_SCHEMA
                )
            )
        } catch (_: LlmException) {
            return null
        }

        val said = HOLDS.find(input = reply)?.groupValues?.last()
        return Held.entries.firstOrNull { it.written == said }
    }

    private companion object {
        const val MAX_TOKENS = 16
        val HOLDS = Regex(pattern = "\"${FoundAnswerPrompt.HOLDS}\"\\s*:\\s*\"(\\w+)\"")
    }
}
