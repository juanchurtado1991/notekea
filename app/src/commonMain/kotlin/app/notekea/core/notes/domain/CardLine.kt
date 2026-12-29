package app.notekea.core.notes.domain

import app.notekea.core.domain.markdown.LineMarks

/**
 * A study card's line, `Question::Answer`, as the Spaced Repetition plugin reads it, without its schedule or source
 * comment. A two-way card (`:::`) is studied both ways.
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

        /** One side's part of a schedule, `!YYYY-MM-DD,interval,ease`. */
        val SCHEDULE_PART = Regex(PART)

        /** One part per side, so a two-way card's may have two. */
        val SCHEDULE = Regex("$SCHEDULE_OPEN(?:$PART)++$SCHEDULE_CLOSE")
        val SOURCE = Regex("<!--source:(.*?)-->")
        private const val COLON = ":"
        private val COLONS = Regex(":{3,}")
        private val BREAK = Regex("\\s*\\n\\s*")

        /** Null when [line] holds none, or only half of one. */
        fun of(line: String): CardLine? {
            if (SEPARATOR !in line) return null

            val content = SOURCE
                .replace(
                    SCHEDULE.replace(line, ""),
                    ""
                ).trim()

            // The marks of the item or quote the card is in are no part of its question: `1. [ ] Q::A` asks "Q", and
            // `1\. Step::A`, as [rewritten] writes a question that opens with a mark, asks "1. Step".
            val start = LineMarks.of(content).itemTextStart
            val marks = content.substring(0, start)

            val isTwoWay = TWO_WAY_SEPARATOR in content
            val separator = if (isTwoWay) TWO_WAY_SEPARATOR else SEPARATOR

            val written = content
                .substring(startIndex = start)
                .substringBefore(separator)
                .trim()

            val question = LineMarks.unescaped(written, marks)

            val answer = content.substringAfter(separator).trim()
            val isHalf = question.isEmpty() || answer.isEmpty()
            if (isHalf) return null
            return CardLine(question, answer, isTwoWay)
        }

        /** [line] with another [question] and [answer]; its marks, list or quote place, way and what follows stay. */
        fun rewritten(line: String, question: String, answer: String): String {
            val marks = line.substring(
                0,
                LineMarks.of(line).itemTextStart
            )

            val kept = (SOURCE.findAll(input = line) + SCHEDULE.findAll(line))
                .sortedBy { it.range.first }
                .joinToString("") {
                    " " + it.value
                }

            val wording = written(
                question,
                answer,
                marks,
                of(line = line)?.isTwoWay == true
            )

            return marks + wording + kept
        }

        /**
         * A card's words after [marks], read back the same by [of]: one line, its first `::` (`:::` when [isTwoWay])
         * ending the question, an opening mark escaped.
         */
        fun written(
            question: String,
            answer: String,
            marks: String = "",
            isTwoWay: Boolean = false
        ): String = LineMarks.escaped(
            words = oneLine(question).replace(SEPARATOR, COLON),
            marks = marks
        ) + (if (isTwoWay) TWO_WAY_SEPARATOR + oneLine(answer) else SEPARATOR + oneWayAnswer(answer))

        // `:::` anywhere makes a card two-way: the answer of a one-way card has none, nor a colon beside the separator.
        private fun oneWayAnswer(text: String): String {
            val answer = oneLine(text).replace(COLONS, SEPARATOR)
            return if (answer.startsWith(COLON)) " $answer" else answer
        }

        private fun oneLine(text: String): String = text.replace(regex = BREAK, replacement = " ").trim()

        /** Whether [line] is only a card's schedule, written on the line below the card's. */
        fun isSchedule(line: String): Boolean = SCHEDULE.matches(line.trim())
    }
}
