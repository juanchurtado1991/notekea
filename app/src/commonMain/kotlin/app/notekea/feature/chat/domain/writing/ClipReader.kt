package app.notekea.feature.chat.domain.writing

import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ModelQuestion
import app.notekea.feature.chat.domain.prompt.ClipPrompt
import app.notekea.feature.chat.domain.turn.TaskChoice
import app.notekea.feature.chat.domain.turn.TurnTask

internal class ClipReader(private val llmEngine: LlmEngine) {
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
