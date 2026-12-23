package app.notekea.chat.domain.answer

import app.notekea.core.domain.markdown.MarkdownCode

/**
 * What in an answer is a citation `[n]`: one rule for checking a stopped answer ([AnswerCitations]), drawing it and its
 * follow-ups, so a renumbered citation is the one drawn.
 */
// A citation numbers an excerpt from 1, up to three digits ("[202311081234]" is a note's own number, "[0]" an index),
// and is no link the model wrote ("[1](https://…)"), nothing in code, and no index of a name only code
// writes: one with `_` or `$` ("my_list[1]"). Glued to any other word it is a citation ("the coast[1]",
// "iOS[1]", "the 1990s[2]", "Node.js[1]"), as are several in a row ("water[3][2]"): prose writes dots,
// digits and capitals in names too.
object CitationMarks {
    /** A citation of excerpt [number] at [range] of the text. */
    data class Mark(
        val number: Int,
        val range: IntRange
    )

    private val MARK = Regex("""\[([1-9]\d{0,2})](?!\()""")

    // The name a mark is glued to, read past the marks between them: "m[1][2]" reads "m" for both.
    private val NAME_BEFORE = Regex("""([\p{L}\p{N}_$.]*)(?:\[\d+])*$""")
    private val CODE_NAME = Regex("""[_$]""")

    // The space between a citation and the punctuation that ends its sentence, not a word's own dot ("[7] .env").
    private val SPACE_BEFORE_END = Regex("""^[ \t]+(?=[.,;:!?]+(?:\s|$))""")
    private const val OPEN = "("
    private const val CLOSE = ")"
    private const val NO_SPACE_AFTER = "(\n"

    // Enough of the text before a mark to read the name it is glued to.
    private const val NAME_REACH = 120

    /** The citations of [text], in order. */
    fun of(text: String): List<Mark> {
        val code = MarkdownCode.rangesOf(text)

        return MARK
            .findAll(input = text)
            .filterNot { match -> isQuoted(code, match) }
            .filterNot { match -> isIndex(text, match.range.first) }
            .map {
                Mark(
                    it.groupValues[1].toInt(),
                    it.range
                )
            }.toList()
    }

    /**
     * [text] with each citation as [written] says by its number, a space before it; one it gives null for is dropped,
     * with the space or the brackets around it.
     */
    fun replaced(text: String, written: (number: Int) -> String?): String {
        val marks = of(text)
        if (marks.isEmpty()) return text
        val cited = StringBuilder(text.substring(0, marks.first().range.first))

        marks.forEachIndexed { index, mark ->
            val link = written(mark.number)
            val next = marks.getOrNull(index + 1)?.range?.first ?: text.length
            val after = text.substring(mark.range.last + 1, next)
            cited.trimEndSpaces()

            val isAlone =
                link == null &&
                    cited.endsWith(OPEN) &&
                    after.startsWith(CLOSE)

            if (isAlone) {
                cited.deleteAt(cited.lastIndex)
                cited.trimEndSpaces()
            }

            if (link != null) {
                val isSpaced = cited.isNotEmpty() && cited.last() !in NO_SPACE_AFTER
                if (isSpaced) cited.append(' ')
                cited.append(link)
            }

            cited.append(SPACE_BEFORE_END.replace(if (isAlone) after.drop(1) else after, ""))
        }

        return cited.toString()
    }

    /** [text] without its citations: what a source numbers for itself is no number of the text written from it. */
    fun without(text: String): String = replaced(text) { null }

    private fun StringBuilder.trimEndSpaces() {
        while (lastOrNull() == ' ' || lastOrNull() == '\t') deleteAt(lastIndex)
    }

    private fun isQuoted(code: List<IntRange>, match: MatchResult): Boolean = code.any {
        match.range.first in it
    }

    private fun isIndex(text: String, start: Int): Boolean {
        val before = text.substring(
            maxOf(0, start - NAME_REACH),
            start
        )

        val name = NAME_BEFORE
            .find(before)
            ?.groupValues
            ?.get(1)
            .orEmpty()

        return CODE_NAME.containsMatchIn(name)
    }
}
