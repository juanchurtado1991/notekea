package app.notekea.chat.domain.finish

import app.notekea.chat.domain.prompt.NamesPrompt
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ModelQuestion

/**
 * The names an answer writes, copied by the model and looked for by the code: a capital tells no name in German, where
 * every noun has one, nor in Arabic or Japanese, which have none.
 */
internal class AnswerNames(private val llmEngine: LlmEngine) {
    /** The names an answer [gives], and those it sets [aside]: "Harrow already has", of who still has to sign. */
    class Names(val gives: List<String>, val aside: List<String>)

    /**
     * The names [text] writes, as the answer to [asked]; null when the model fails, its reply is not read, or it copies
     * one [text] has not.
     */
    suspend fun of(asked: String, text: String): Names? {
        val tokens = llmEngine.countTokens(text) * EACH_TOKENS + SPARE_TOKENS

        val reply = ModelQuestion
            .jsonOf(llmEngine, NamesPrompt.of(asked, text), tokens, NamesPrompt.SCHEMA)
            ?: return null

        val gives = namesIn(GIVEN, reply, text) ?: return null
        val aside = namesIn(ASIDE, reply, text) ?: return null
        return Names(gives, aside)
    }

    /** Whether [sources] write every name, date and figure [answer], to [asked], does; not when no names are read. */
    suspend fun isBacked(asked: String, answer: String, sources: List<String>): Boolean {
        val written = sources.joinToString("\n")
        if (!AnswerFacts.isFigured(answer, written)) return false

        val names = of(asked, answer) ?: return false
        return (names.gives + names.aside).all { AnswerFacts.isNameIn(it, written) }
    }

    // The names of a [list] of the [reply]; null when it has none, or a name of it is not in [text].
    private fun namesIn(list: Regex, reply: String, text: String): List<String>? {
        val written = list.find(input = reply)?.groupValues?.last() ?: return null

        return NAME
            .findAll(input = written)
            .map { it.groupValues.last() }
            .toList()
            .takeIf { names -> names.all { AnswerFacts.isNameIn(it, text) } }
    }

    private companion object {
        // Room for every word of the text as a name: one and what parts it from the next are two tokens there at least,
        // and four with its quotes and comma. A list cut short would not be read, and a true answer pass for made up.
        const val EACH_TOKENS = 2

        // The JSON around the two lists.
        const val SPARE_TOKENS = 24
        val GIVEN = listNamed(NamesPrompt.NAMES)
        val ASIDE = listNamed(NamesPrompt.ASIDE)
        val NAME = Regex("\"([^\"]+)\"")

        fun listNamed(name: String) = Regex("\"$name\"\\s*:\\s*\\[([^\\]]*)\\]")
    }
}
