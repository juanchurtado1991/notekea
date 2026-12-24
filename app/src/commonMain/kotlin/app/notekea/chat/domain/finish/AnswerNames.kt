package app.notekea.chat.domain.finish

import app.notekea.chat.domain.prompt.NamesPrompt
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ModelQuestion

/**
 * The names an answer writes, copied by the model and looked for by the code: a capital tells no name in German, where
 * every noun has one, nor in Arabic or Japanese, which have none.
 */
internal class AnswerNames(private val llmEngine: LlmEngine) {
    /** The names [text] writes; null when the model fails, its reply is not read, or it copies one [text] has not. */
    suspend fun of(text: String): List<String>? {
        val reply = ModelQuestion
            .jsonOf(llmEngine, NamesPrompt.of(text), MAX_TOKENS, NamesPrompt.SCHEMA)
            ?: return null

        val list = LIST.find(input = reply)?.groupValues?.last() ?: return null

        return NAME
            .findAll(input = list)
            .map { it.groupValues.last() }
            .toList()
            .takeIf { names -> names.all { AnswerFacts.isNameIn(it, text) } }
    }

    /** Whether [sources] write every name, date and figure [answer] does; not when its names cannot be read. */
    suspend fun isBacked(answer: String, sources: List<String>): Boolean {
        val written = sources.joinToString("\n")
        if (!AnswerFacts.isFigured(answer, written)) return false

        return CAPITAL.findAll(answer).all { AnswerFacts.isNameIn(it.value, written) }
    }

    private companion object {
        const val MAX_TOKENS = 160
        val CAPITAL = Regex("\\p{Lu}\\p{L}{2,}")
        val LIST = Regex("\"${NamesPrompt.NAMES}\"\\s*:\\s*\\[([^\\]]*)\\]")
        val NAME = Regex("\"([^\"]+)\"")
    }
}
