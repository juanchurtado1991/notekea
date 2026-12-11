package app.notekea.core.notes.domain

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

        // Looked for before the one-way separator, as the plugin does: `Q:::A` was read as `Q` and `:A` (code review
        // of 2026-12-11).
        const val TWO_WAY_SEPARATOR = ":::"

        /**
         * A card's schedule: one `!YYYY-MM-DD,interval,ease` part per side, so a two-way card's may have two
         * (`<!--SR:!2026-12-01,3,250!2026-12-02,4,270-->`).
         */
        val SCHEDULE = Regex(pattern = "<!--SR:(?:!\\d{4}-\\d{2}-\\d{2},\\d+,\\d+)+-->")
        val SOURCE = Regex(pattern = "<!--source:(.*?)-->")
        private const val LIST_MARK = "- "

        /** The card [line] holds; null when it holds none, or only half of one. */
        fun of(line: String): CardLine? {
            if (SEPARATOR !in line) return null

            val content = SOURCE.replace(
                input = SCHEDULE.replace(input = line, replacement = ""),
                replacement = ""
            ).trim()

            val isTwoWay = TWO_WAY_SEPARATOR in content
            val separator = if (isTwoWay) TWO_WAY_SEPARATOR else SEPARATOR

            val question = content
                .substringBefore(delimiter = separator)
                .trim()
                .removePrefix(prefix = LIST_MARK)
                .trim()

            val answer = content.substringAfter(delimiter = separator).trim()
            val isHalf = question.isEmpty() || answer.isEmpty()
            if (isHalf) return null
            return CardLine(question = question, answer = answer, isTwoWay = isTwoWay)
        }

        /** Whether [line] is only a card's schedule, written on the line below the card's. */
        fun isSchedule(line: String): Boolean = SCHEDULE.matches(input = line.trim())
    }
}
