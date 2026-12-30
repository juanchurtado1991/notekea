package app.notekea.feature.chat.domain.writing

import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ModelQuestion
import app.notekea.feature.chat.domain.model.ModelJson
import app.notekea.feature.chat.domain.model.fieldsOf
import app.notekea.feature.chat.domain.prompt.ClipPrompt
import app.notekea.feature.chat.domain.turn.TaskChoice
import app.notekea.feature.chat.domain.turn.TurnTask

internal class ClipReader(private val llmEngine: LlmEngine, private val modelJson: ModelJson) {
    suspend fun of(request: TurnTask): ClipAsked {
        val chosen = (request.choice as? TaskChoice.Clip)?.takeIf { request.after.isEmpty() }
        return chosen?.asked ?: askedOf(fieldsOf(request.words))
    }

    private suspend fun fieldsOf(words: String): Map<String, String> = ModelQuestion
        .fieldsOf(
            llmEngine,
            modelJson,
            ClipPrompt.of(words),
            MAX_TOKENS,
            ClipPrompt.SCHEMA
        ).orEmpty()

    private fun askedOf(fields: Map<String, String>): ClipAsked {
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
    }
}
