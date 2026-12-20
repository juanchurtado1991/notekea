package app.notekea.core.notes.domain

import app.notekea.core.domain.markdown.LineMarks

/**
 * A study card's line, `Question::Answer`, as Obsidian's Spaced Repetition plugin reads it, without its schedule
 * (`<!--SR:!YYYY-MM-DD,interval,ease-->`) or the sentence it comes from (`<!--source: …-->`).
 */
data class CardLine(
    val question: String,
    val answer: String
) {
    companion object {
        const val SEPARATOR = "::"
        val SCHEDULE = Regex(pattern = "<!--SR:!(\\d{4})-(\\d{2})-(\\d{2}),(\\d+),(\\d+)-->")
        val SOURCE = Regex(pattern = "<!--source:(.*?)-->")
        private val BREAK = Regex(pattern = "\\s*\\n\\s*")

        /** The card [line] holds; null when it holds none, or only half of one. */
        fun of(line: String): CardLine? {
            if (SEPARATOR !in line) return null

            val content = SOURCE.replace(
                input = SCHEDULE.replace(input = line, replacement = ""),
                replacement = ""
            ).trim()

            // The marks of the item or quote the card is in are no part of its question: `1. [ ] Q::A` asks "Q", and
            // `1\. Step::A`, as [rewritten] writes a question that opens with a mark, asks "1. Step".
            val start = LineMarks.of(line = content).itemTextStart
            val marks = content.substring(startIndex = 0, endIndex = start)

            val written = content
                .substring(startIndex = start)
                .substringBefore(delimiter = SEPARATOR)
                .trim()

            val question = LineMarks.unescaped(words = written, marks = marks)

            val answer = content.substringAfter(delimiter = SEPARATOR).trim()
            val isHalf = question.isEmpty() || answer.isEmpty()
            if (isHalf) return null
            return CardLine(question = question, answer = answer)
        }

        /**
         * The card's [line] with another [question] and [answer]: the marks [of] leaves out of the question, its place
         * in a list or quote, and what is after them stay.
         */
        fun rewritten(line: String, question: String, answer: String): String {
            val marks = line.substring(
                startIndex = 0,
                endIndex = LineMarks.of(line = line).itemTextStart
            )

            val kept = (SOURCE.findAll(input = line) + SCHEDULE.findAll(input = line))
                .sortedBy { it.range.first }
                .joinToString(separator = "") {
                    " " + it.value
                }

            return marks + written(question = question, answer = answer, marks = marks) + kept
        }

        /**
         * A card's words as a line holds them after [marks], read back the same by [of]: one line, its first `::`
         * ending the question, and a mark that opens the question there escaped ([LineMarks.escaped]).
         */
        fun written(question: String, answer: String, marks: String = ""): String =
            LineMarks.escaped(
                words = oneLine(text = question),
                marks = marks
            ) + SEPARATOR + oneLine(text = answer)

        /** A card is one line, and its first `::` ends its question. */
        private fun oneLine(text: String): String = text
            .replace(regex = BREAK, replacement = " ")
            .replace(oldValue = SEPARATOR, newValue = ":")
            .trim()

        /** Whether [line] is only a card's schedule, written on the line below the card's. */
        fun isSchedule(line: String): Boolean = SCHEDULE.matches(input = line.trim())
    }
}
