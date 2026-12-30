package app.notekea.feature.chat.domain.answer

import app.notekea.core.common.markdown.MarkdownCode

// Glued to a word it is still a citation; only names with `_` or `$` ("my_list[1]") are indexes.
object CitationMarks {
    data class Mark(val number: Int, val range: IntRange)

    private val MARK = Regex("""\[([1-9]\d{0,2})](?!\()""")

    private val NAME_BEFORE = Regex("""([\p{L}\p{N}_$.]*)(?:\[\d+])*$""")
    private val CODE_NAME = Regex("""[_$]""")

    private const val NAME_REACH = 120

    fun of(text: String): List<Mark> {
        val code = MarkdownCode.rangesOf(text)

        return MARK
            .findAll(input = text)
            .filterNot { match -> isQuoted(code, match) }
            .filterNot { match -> isIndex(text, match.range.first) }
            .map {
                Mark(it.groupValues[1].toInt(), it.range)
            }.toList()
    }

    private fun isQuoted(code: List<IntRange>, match: MatchResult): Boolean = code.any {
        match.range.first in it
    }

    private fun isIndex(text: String, start: Int): Boolean {
        val before = text.substring(maxOf(0, start - NAME_REACH), start)

        val name = NAME_BEFORE
            .find(before)
            ?.groupValues
            ?.get(1)
            .orEmpty()

        return CODE_NAME.containsMatchIn(name)
    }
}
