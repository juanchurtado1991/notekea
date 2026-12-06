package app.notekea.suggestions.domain

import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ReplyText

/**
 * Whether a line one note writes about another says a number, date, amount or name for something that the other
 * note says differently: the code chose the line and the note, the model only answers yes or no.
 */
class FactCheck(private val llmEngine: LlmEngine) {
    suspend fun contradicts(line: String, title: String, text: String): Boolean {
        val question = "The note \"$title\" says:\n\n${text.take(n = MOST_CHARACTERS)}\n\n" +
            "Another note says about it:\n\"$line\"\n\n" +
            "Does that line give a number, date, amount or name for something that the note \"$title\" gives " +
            "differently? A thing the note does not mention is no contradiction. Answer only yes or no."

        val reply = ReplyText.of(
            llmEngine = llmEngine,
            messages = listOf(ChatMessage(role = ChatRole.USER, text = question)),
            options = GenerationOptions(maxTokens = MOST_TOKENS, temperature = 0f)
        )

        return reply.trim().lowercase().startsWith(prefix = YES)
    }

    private companion object {
        const val MOST_CHARACTERS = 2_500
        const val MOST_TOKENS = 4
        const val YES = "yes"
    }
}
