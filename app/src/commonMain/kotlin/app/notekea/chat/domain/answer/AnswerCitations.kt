package app.notekea.chat.domain.answer

/**
 * The citations of an answer written over numbered excerpts: a citation of an excerpt that was not given is dropped,
 * and the cited ones are numbered again from 1 in the order they first appear, so the answer lists only its sources.
 */
object AnswerCitations {
    // The space between a citation and the punctuation that ends its sentence, not a word's own dot ("[7] .env").
    private val SPACE_BEFORE_END = Regex("""^[ \t]+(?=[.,;:!?]+(?:\s|$))""")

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

        val firstMark = marks.firstOrNull()?.range?.first ?: checked.length
        val cited = StringBuilder(checked.substring(0, firstMark))

        marks.forEachIndexed { index, mark ->
            // The space before a citation goes with it: one is written back before each kept, none for one dropped.
            val position = order.indexOf(mark.number)
            cited.trimEndSpaces()
            if (position >= 0) cited.append(" [${position + 1}]")

            val next = marks.getOrNull(index + 1)?.range?.first ?: checked.length
            val after = checked.substring(mark.range.last + 1, next)
            cited.append(SPACE_BEFORE_END.replace(after, ""))
        }

        return Answer(
            cited.toString().trim(),
            order.mapIndexed { index, excerpt ->
                read[excerpt - 1].copy(index + 1)
            }
        )
    }

    private fun StringBuilder.trimEndSpaces() {
        while (lastOrNull()?.isWhitespace() == true) deleteAt(lastIndex)
    }
}
