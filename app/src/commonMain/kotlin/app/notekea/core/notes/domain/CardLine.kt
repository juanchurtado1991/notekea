package app.notekea.core.notes.domain

import app.notekea.core.domain.markdown.LineMarks

/**
 * A study card's line, `Question::Answer`, as Obsidian's Spaced Repetition plugin reads it, without its schedule
 * (`<!--SR:!YYYY-MM-DD,interval,ease-->`) or the sentence it comes from (`<!--source: …-->`). A two-way card,
 * `Question:::Answer` ([isTwoWay]), is studied both ways.
 */
data class CardLine(
    val question: String,
    val answer: String,
    val isTwoWay: Boolean = false
) {
    companion object {
        const val SEPARATOR = "::"

        // Looked for before the one-way separator, as the plugin does: `Q:::A` asks `Q`, not `:A`.
        const val TWO_WAY_SEPARATOR = ":::"

        const val SCHEDULE_OPEN = "<!--SR:"
        const val SCHEDULE_CLOSE = "-->"
        private const val PART = "!(\\d{4})-(\\d{2})-(\\d{2}),(\\d+),(\\d+)"

        /** One side's part of a schedule, `!YYYY-MM-DD,interval,ease`: year, month, day, interval and ease. */
        val SCHEDULE_PART = Regex(pattern = PART)

        /**
         * A card's schedule: one part per side, so a two-way card's may have two
         * (`<!--SR:!2026-12-01,3,250!2026-12-02,4,270-->`).
         */
        val SCHEDULE = Regex(pattern = "$SCHEDULE_OPEN(?:$PART)+$SCHEDULE_CLOSE")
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

            val isTwoWay = TWO_WAY_SEPARATOR in content
            val separator = if (isTwoWay) TWO_WAY_SEPARATOR else SEPARATOR

            val written = content
                .substring(startIndex = start)
                .substringBefore(delimiter = separator)
                .trim()

            val question = LineMarks.unescaped(words = written, marks = marks)

            val answer = content.substringAfter(delimiter = separator).trim()
            val isHalf = question.isEmpty() || answer.isEmpty()
            if (isHalf) return null
            return CardLine(question = question, answer = answer, isTwoWay = isTwoWay)
        }

        /**
         * The card's [line] with another [question] and [answer]: the marks [of] leaves out of the question, its place
         * in a list or quote, its way (one or two) and what is after them stay.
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

            val wording = written(
                question = question,
                answer = answer,
                marks = marks,
                isTwoWay = of(line = line)?.isTwoWay == true
            )

            return marks + wording + kept
        }

        /**
         * A card's words as a line holds them after [marks], read back the same by [of]: one line, its first `::`
         * (`:::` for a two-way card, [isTwoWay]) ending the question, and a mark that opens the question there escaped
         * ([LineMarks.escaped]).
         */
        fun written(
            question: String,
            answer: String,
            marks: String = "",
            isTwoWay: Boolean = false
        ): String = LineMarks.escaped(
            words = oneLine(text = question),
            marks = marks
        ) + (if (isTwoWay) TWO_WAY_SEPARATOR else SEPARATOR) + oneLine(text = answer)

        /** A card is one line, and its first `::` ends its question. */
        private fun oneLine(text: String): String = text
            .replace(regex = BREAK, replacement = " ")
            .replace(oldValue = SEPARATOR, newValue = ":")
            .trim()

        /** Whether [line] is only a card's schedule, written on the line below the card's. */
        fun isSchedule(line: String): Boolean = SCHEDULE.matches(input = line.trim())
    }
}
