package app.notekea.chat.domain.writing

import app.notekea.chat.domain.prompt.ClipPrompt
import app.notekea.chat.domain.turn.TaskChoice
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ModelQuestion

/** What a request to clip a page says of the pages it links, read by the model in whatever language it is written. */
internal class ClipReader(private val llmEngine: LlmEngine) {
    /** What the person chose in the chat's question, until they say more; else the model's. Unread, it says neither. */
    suspend fun of(request: TurnTask): ClipAsked {
        val chosen = (request.choice as? TaskChoice.Clip)?.takeIf { request.after.isEmpty() }
        return chosen?.asked ?: askedOf(replyTo(request.words))
    }

    private suspend fun replyTo(words: String): String = ModelQuestion
        .jsonOf(
            llmEngine,
            ClipPrompt.of(words),
            MAX_TOKENS,
            ClipPrompt.SCHEMA
        ).orEmpty()

    private fun askedOf(reply: String): ClipAsked {
        val fields = FIELD.findAll(input = reply).associate {
            it.groupValues[1] to it.groupValues[2]
        }

        val levels = fields[ClipPrompt.LEVELS]?.toIntOrNull() ?: 0
        val isWhole = fields[ClipPrompt.SITE] == "true"

        val depth = if (isWhole) ClipAsked.FULL_DEPTH else levels.coerceIn(1, MAX_DEPTH)

        return ClipAsked(
            fields[ClipPrompt.PAGES] == ClipPrompt.ONE,
            isWhole ||
                levels > 0 ||
                fields[ClipPrompt.PAGES] == ClipPrompt.LINKED,
            fields[ClipPrompt.EVERY] == "true",
            depth = depth
        )
    }

    private companion object {
        const val MAX_TOKENS = 60
        const val MAX_DEPTH = 3
        val FIELD = Regex("\"(\\w+)\"\\s*:\\s*\"?(\\w+)\"?")
    }
}
