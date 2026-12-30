package app.notekea.core.notes.domain.cards

import app.notekea.core.common.markdown.LineMarks

data class CardLine(
    val question: String,
    val answer: String,
    val isTwoWay: Boolean = false
) {
    companion object {
        const val SEPARATOR = "::"

        // Checked before `::`, as the plugin does: `Q:::A` asks `Q`, not `:A`.
        const val TWO_WAY_SEPARATOR = ":::"

        const val SCHEDULE_OPEN = "<!--SR:"
        const val SCHEDULE_CLOSE = "-->"
        private const val PART = "!(\\d{4})-(\\d{2})-(\\d{2}),(\\d+),(\\d+)"

        val SCHEDULE_PART = Regex(PART)

        val SCHEDULE = Regex("$SCHEDULE_OPEN(?:$PART)++$SCHEDULE_CLOSE")
        val SOURCE = Regex("<!--source:(.*?)-->")
        private const val COLON = ":"
        private val COLONS = Regex(":{3,}")
        private val BREAK = Regex("\\s*\\n\\s*")

        fun of(line: String): CardLine? {
            if (SEPARATOR !in line) return null

            val content = SOURCE
                .replace(SCHEDULE.replace(line, ""), "")
                .trim()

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

        fun rewritten(line: String, question: String, answer: String): String {
            val marks = line.substring(0, LineMarks.of(line).itemTextStart)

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

        fun written(
            question: String,
            answer: String,
            marks: String = "",
            isTwoWay: Boolean = false
        ): String = LineMarks.escaped(
            words = oneLine(question).replace(SEPARATOR, COLON),
            marks = marks
        ) + (if (isTwoWay) TWO_WAY_SEPARATOR + oneLine(answer) else SEPARATOR + oneWayAnswer(answer))

        // `:::` anywhere makes a card two-way, so a one-way answer has none.
        private fun oneWayAnswer(text: String): String {
            val answer = oneLine(text).replace(COLONS, SEPARATOR)
            return if (answer.startsWith(COLON)) " $answer" else answer
        }

        private fun oneLine(text: String): String = text.replace(regex = BREAK, replacement = " ").trim()

        fun isSchedule(line: String): Boolean = SCHEDULE.matches(line.trim())
    }
}
