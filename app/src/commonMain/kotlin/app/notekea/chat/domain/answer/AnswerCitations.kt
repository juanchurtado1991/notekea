package app.notekea.chat.domain.answer

import app.notekea.core.domain.markdown.MarkdownCode

/**
 * The citations of an answer written over numbered excerpts: a citation of an excerpt that was not given is dropped,
 * and the cited ones are numbered again from 1 in the order they first appear, so the answer lists only its sources.
 */
object AnswerCitations {
    // Up to three digits: "[202311081234]" is a note's own number, not a citation, and no Int holds it. One glued to
    // a name ("args[1]", "m[1][2]") or in code is an index (review 2026-12-11: "args[1]" became "args [1]" and a
    // source, "list[0]" lost its "[0]").
    private val CITATION =
        Regex(pattern = """\s*(?<!\w|\w\[\d{1,3}]|\w\[\d{1,3}]\[\d{1,3}])\[(\d{1,3})]""")
    private val SPACE_BEFORE_MARK = Regex(pattern = """\s+([.,;:!?])""")

    /** [text], written over [read] (excerpt `[n]` is `read[n - 1]`), with its citations checked and renumbered. */
    fun of(text: String, read: List<AnswerSource>): Answer {
        // Sums written out are done again: a small model adds badly.
        val checked = SumsChecked.corrected(text = text)

        val order = mutableListOf<Int>()
        val code = MarkdownCode.rangesOf(text = checked)

        val citations = CITATION.findAll(input = checked).filterNot {
            isIn(code = code, match = it)
        }

        citations.forEach { match ->
            val excerpt = match.groupValues[1].toInt()
            val isGiven = excerpt in 1..read.size
            if (isGiven && excerpt !in order) order += excerpt
        }

        val cited = CITATION.replace(input = checked) { match ->
            val position = order.indexOf(element = match.groupValues[1].toInt())

            when {
                isIn(code = code, match = match) -> match.value
                position < 0 -> ""
                else -> " [${position + 1}]"
            }
        }

        return Answer(
            text = SPACE_BEFORE_MARK.replace(
                input = cited.trim(),
                replacement = "$1"
            ),
            sources = order.mapIndexed { index, excerpt ->
                read[excerpt - 1].copy(number = index + 1)
            },
            read = read
        )
    }

    private fun isIn(code: List<IntRange>, match: MatchResult): Boolean = code.any {
        match.range.last in it
    }
}
