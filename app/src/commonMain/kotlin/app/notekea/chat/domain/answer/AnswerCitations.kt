package app.notekea.chat.domain.answer

/**
 * The citations of an answer written over numbered excerpts: a citation of an excerpt that was not given is dropped,
 * and the cited ones are numbered again from 1 in the order they first appear, so the answer lists only its sources.
 */
object AnswerCitations {
    /** [text], written over [read] (excerpt `[n]` is `read[n - 1]`), with its citations checked and renumbered. */
    fun of(text: String, read: List<AnswerSource>): Answer {
        // Sums written out are done again: a small model adds badly.
        val checked = SumsChecked.corrected(text)

        val order = CitationMarks
            .of(checked)
            .map { it.number }
            .filter {
                it in 1..read.size
            }.distinct()

        val cited = CitationMarks.replaced(checked) { number ->
            order
                .indexOf(number)
                .takeIf { it >= 0 }
                ?.let { "[${it + 1}]" }
        }

        return Answer(
            cited.trim(),
            order.mapIndexed { index, excerpt ->
                read[excerpt - 1].copy(index + 1)
            }
        )
    }
}
