package app.notekea.chat.domain.writing

import app.notekea.chat.domain.prompt.ClipPrompt
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.LlmException
import app.notekea.core.llm.domain.ReplyText

/** What a request to clip a page says of the pages it links, read by the model in whatever language it is written. */
internal class ClipReader(private val llmEngine: LlmEngine) {
    /** The app's own request is what the person chose in its question; any other is asked. Unread, it says neither. */
    suspend fun of(
        request: String
    ): ClipAsked = ClipRequest.askedIn(request = request) ?: askedOf(reply = replyTo(request))

    private suspend fun replyTo(request: String): String = try {
        ReplyText.of(
            llmEngine = llmEngine,
            messages = ClipPrompt.of(said = PastedText.wordsOf(request = request)),
            options = GenerationOptions(
                maxTokens = MAX_TOKENS,
                temperature = 0f,
                jsonSchema = ClipPrompt.SCHEMA
            )
        )
    } catch (_: LlmException) {
        ""
    }

    private fun askedOf(reply: String): ClipAsked {
        val fields = FIELD.findAll(input = reply).associate {
            it.groupValues[1] to it.groupValues[2]
        }

        val levels = fields[ClipPrompt.LEVELS]?.toIntOrNull() ?: 0
        val isWhole = fields[ClipPrompt.SITE] == "true"

        val depth = if (isWhole) ClipAsked.FULL_DEPTH else levels.coerceIn(1, MAX_DEPTH)

        return ClipAsked(
            isOnly = fields[ClipPrompt.PAGES] == ClipPrompt.ONE,
            isSection = isWhole ||
                levels > 0 ||
                fields[ClipPrompt.PAGES] == ClipPrompt.LINKED,
            isEvery = fields[ClipPrompt.EVERY] == "true",
            depth = depth
        )
    }

    private companion object {
        const val MAX_TOKENS = 60
        const val MAX_DEPTH = 3
        val FIELD = Regex(pattern = "\"(\\w+)\"\\s*:\\s*\"?(\\w+)\"?")
    }
}
