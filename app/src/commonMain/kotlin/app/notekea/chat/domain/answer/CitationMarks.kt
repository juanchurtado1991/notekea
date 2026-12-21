package app.notekea.chat.domain.answer

import app.notekea.core.domain.markdown.MarkdownCode

/**
 * What in an answer is a citation `[n]`: the one rule of the check of a stopped answer ([AnswerCitations]), the chat's
 * drawing of it and its follow-ups, so a citation renumbered is the citation drawn (code review 2026-12-11).
 */
// A citation numbers an excerpt from 1, up to three digits ("[202311081234]" is a note's own number, "[0]" an index),
// and is no link the model wrote ("[1](https://…)"), nothing in code, and no index of a name written as code: one with
// `_`, `$`, a dot inside, letters and digits mixed, or a capital after a small letter ("my_list[1]", "row.cells[2]",
// "itemList[1]"). Glued to a plain word it is a citation ("the coast[1]"), as are several in a row ("water[3][2]").
object CitationMarks {
    /** A citation of excerpt [number] at [range] of the text. */
    data class Mark(
        val number: Int,
        val range: IntRange
    )

    private val MARK = Regex(pattern = """\[([1-9]\d{0,2})](?!\()""")

    // The name a mark is glued to, read past the marks between them: "m[1][2]" reads "m" for both.
    private val NAME_BEFORE = Regex(pattern = """([\p{L}\p{N}_$.]*)(?:\[\d+])*$""")
    private val CODE_NAME =
        Regex(pattern = """[_$]|\.[\p{L}\p{N}]|\p{L}\p{N}|\p{N}\p{L}|\p{Ll}\p{Lu}""")

    // Enough of the text before a mark to read the name it is glued to.
    private const val NAME_REACH = 120

    /** The citations of [text], in order. */
    fun of(text: String): List<Mark> {
        val code = MarkdownCode.rangesOf(text = text)

        return MARK
            .findAll(input = text)
            .filterNot { match -> isQuoted(code = code, match = match) }
            .filterNot { match -> isIndex(text = text, start = match.range.first) }
            .map {
                Mark(
                    number = it.groupValues[1].toInt(),
                    range = it.range
                )
            }
            .toList()
    }

    private fun isQuoted(code: List<IntRange>, match: MatchResult): Boolean = code.any {
        match.range.first in it
    }

    private fun isIndex(text: String, start: Int): Boolean {
        val before = text.substring(
            startIndex = maxOf(0, start - NAME_REACH),
            endIndex = start
        )

        val name = NAME_BEFORE
            .find(input = before)
            ?.groupValues
            ?.get(1)
            .orEmpty()

        return CODE_NAME.containsMatchIn(input = name)
    }
}
