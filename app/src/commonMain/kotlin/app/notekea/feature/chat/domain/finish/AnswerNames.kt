package app.notekea.feature.chat.domain.finish

import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ModelQuestion
import app.notekea.feature.chat.domain.model.ModelJson
import app.notekea.feature.chat.domain.model.fieldsOf
import app.notekea.feature.chat.domain.prompt.NamesPrompt

internal class AnswerNames(private val llmEngine: LlmEngine, private val modelJson: ModelJson) {
    class Names(val gives: List<String>, val aside: List<String>)

    suspend fun of(asked: String, text: String): Names? {
        val tokens = llmEngine.countTokens(text) * EACH_TOKENS + SPARE_TOKENS

        val fields = ModelQuestion.fieldsOf(
            llmEngine,
            modelJson,
            NamesPrompt.of(asked, text),
            tokens,
            NamesPrompt.SCHEMA
        )

        val gives = namesIn(text, fields?.get(NamesPrompt.NAMES)) ?: return null
        val aside = namesIn(text, fields?.get(NamesPrompt.ASIDE)) ?: return null
        return Names(gives, aside)
    }

    suspend fun isBacked(asked: String, answer: String, sources: List<String>): Boolean {
        val written = sources.joinToString("\n")
        if (!AnswerFacts.isFigured(answer, written)) return false

        val names = of(asked, answer) ?: return false
        return (names.gives + names.aside).all { AnswerFacts.isNameIn(it, written) }
    }

    private fun namesIn(text: String, list: String?): List<String>? = list
        ?.lines()
        ?.filter { it.isNotEmpty() }
        ?.takeIf { names -> names.all { AnswerFacts.isNameIn(it, text) } }

    private companion object {
        // Room for every word as a name: a cut list would not be read, and a true answer would pass as made up.
        const val EACH_TOKENS = 2

        const val SPARE_TOKENS = 24
    }
}
