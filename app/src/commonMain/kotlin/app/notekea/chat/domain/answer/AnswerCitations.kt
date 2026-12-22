package app.notekea.chat.domain.answer

/**
 * The citations of an answer written over numbered excerpts: a citation of an excerpt that was not given is dropped,
 * and the cited ones are numbered again from 1 in the order they first appear, so the answer lists only its sources.
 */
object AnswerCitations {
    private val SPACE_BEFORE_MARK = Regex("""\s+([.,;:!?])""")

    /** [text], written over [read] (excerpt `[n]` is `read[n - 1]`), with its citations checked and renumbered. */
    fun of(text: String, read: List<AnswerSource>): Answer {
        // Sums written out are done again: a small model adds badly.
        val checked = SumsChecked.corrected(text)
        val marks = CitationMarks.of(checked)

        val order = marks
            .map { it.number }
            .filter {
                it in 1..read.size
            }.distinct()

        val cited = StringBuilder()
        var copied = 0

        marks.forEach { mark ->
            // The space before a citation goes with it: one is written back before each kept, none for one dropped.
            val position = order.indexOf(mark.number)
            cited.appendRange(checked, copied, mark.range.first)
            cited.trimEndSpaces()
            if (position >= 0) cited.append(" [${position + 1}]")
            copied = mark.range.last + 1
        }

        cited.appendRange(checked, copied, checked.length)

        return Answer(
            SPACE_BEFORE_MARK.replace(
                cited.toString().trim(),
                "$1"
            ),
            order.mapIndexed { index, excerpt ->
                read[excerpt - 1].copy(index + 1)
            },
            read
        )
    }

    private fun StringBuilder.trimEndSpaces() {
        while (lastOrNull()?.isWhitespace() == true) deleteAt(lastIndex)
    }
}
