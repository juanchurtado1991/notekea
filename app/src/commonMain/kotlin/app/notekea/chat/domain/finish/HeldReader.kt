package app.notekea.chat.domain.finish

import app.notekea.chat.domain.prompt.FoundAnswerPrompt
import app.notekea.chat.domain.prompt.ToldPrompt
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ModelQuestion

/**
 * How much of what a task asks is in what was found, asked of the model: never read from how an answer is worded,
 * as "Lo siento, no encuentro…" reads like an answer.
 */
internal class HeldReader(private val llmEngine: LlmEngine) {
    private val answerNames = AnswerNames(llmEngine)

    /**
     * How much of [task] is in [found], or backs its [conclusion]; null when the model fails or does not say. Never
     * nothing when the note the task means was read ([isMeantRead]) and what was found backs the conclusion. One that
     * says a change was made, when none was ([isUnchanged]), tells nothing.
     */
    suspend fun of(
        task: String,
        found: List<String>,
        conclusion: String = "",
        isMeantRead: Boolean = false,
        isUnchanged: Boolean = false
    ): Held? {
        val reply = replyOf(
            FoundAnswerPrompt.held(task, found, conclusion),
            FoundAnswerPrompt.HELD_SCHEMA
        )

        val said = HOLDS.find(reply)?.groupValues?.last()
        val held = Held.entries.firstOrNull { it.written == said }

        val isDenied =
            held == Held.NOTHING &&
                conclusion.isNotBlank() &&
                answerNames.isBacked(task, conclusion, found + task)

        // "No one has a dog, two have cats" is an answer, over many notes that write of no dog: said to be nothing, it
        // would be thrown away and the web offered in its place. One that names what nothing found writes is made up,
        // however well it answers. One that tells of the very note asked about may settle nothing, as what is asked is
        // what the chat thinks of it, and is still from that note.
        return when {
            !isDenied -> held
            isTold(task, conclusion, isUnchanged) -> Held.ALL
            isMeantRead && !isUnchanged -> Held.PART
            else -> held
        }
    }

    private suspend fun isTold(task: String, answer: String, isUnchanged: Boolean): Boolean {
        val reply = replyOf(
            ToldPrompt.of(task, answer, isUnchanged),
            ToldPrompt.SCHEMA
        )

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
