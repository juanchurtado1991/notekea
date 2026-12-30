package app.notekea.feature.chat.domain.finish

import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ModelQuestion
import app.notekea.feature.chat.domain.prompt.NamesPrompt

internal class AnswerNames(private val llmEngine: LlmEngine) {
    class Names(val gives: List<String>, val aside: List<String>)

    suspend fun of(asked: String, text: String): Names? {
        val tokens = llmEngine.countTokens(text) * EACH_TOKENS + SPARE_TOKENS

        val reply = ModelQuestion
            .jsonOf(llmEngine, NamesPrompt.of(asked, text), tokens, NamesPrompt.SCHEMA)
            ?: return null

        val gives = namesIn(GIVEN, reply, text) ?: return null
        val aside = namesIn(ASIDE, reply, text) ?: return null
        return Names(gives, aside)
    }

    suspend fun isBacked(asked: String, answer: String, sources: List<String>): Boolean {
        val written = sources.joinToString("\n")
        if (!AnswerFacts.isFigured(answer, written)) return false

        val names = of(asked, answer) ?: return false
        return (names.gives + names.aside).all { AnswerFacts.isNameIn(it, written) }
    }

    private fun namesIn(list: Regex, reply: String, text: String): List<String>? {
        val written = list.find(input = reply)?.groupValues?.last() ?: return null

        return NAME
            .findAll(input = written)
            .map { it.groupValues.last() }
            .toList()
            .takeIf { names -> names.all { AnswerFacts.isNameIn(it, text) } }
    }

    private companion object {
        // Room for every word as a name: a cut list would not be read, and a true answer would pass as made up.
        const val EACH_TOKENS = 2

        const val SPARE_TOKENS = 24
        val GIVEN = listNamed(NamesPrompt.NAMES)
        val ASIDE = listNamed(NamesPrompt.ASIDE)
        val NAME = Regex("\"([^\"]+)\"")

        fun listNamed(name: String) = Regex("\"$name\"\\s*:\\s*\\[([^\\]]*)\\]")
    }
}
