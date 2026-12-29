package app.notekea.chat.domain.tools.app

/**
 * A time of the day as a text writes it: "17:00", "5 pm", "a las 5". [hours] are those it may mean, two when nothing
 * tells the half of the day; [minute] is null when only the hour is a number.
 */
internal class TimeOfDay private constructor(private val hours: Set<Int>, private val minute: Int?) {
    /** Whether [written] says this time: "17:00" says "5 pm", and "16:30" the "halb 5" whose words are not read. */
    fun isKeptBy(written: TimeOfDay): Boolean {
        val isSame = hours.any { it in written.hours } && (minute ?: 0) == (written.minute ?: 0)
        return isSame || (minute == null && written.isBeside(hours))
    }

    // Words beside an hour count minutes from it, or up to half an hour back to it: "5 y cuarto", "5 menos cuarto".
    private fun isBeside(others: Set<Int>): Boolean = minute != null && hours.any { hour ->
        others.any { (hour * HOUR + minute - it * HOUR).mod(DAY) !in HOUR..<DAY - HOUR / 2 }
    }

    companion object {
        private const val HOUR = 60
        private const val HALF_DAY = 12
        private const val HOURS = 24
        private const val DAY = HOURS * HOUR
        private const val AFTERNOON = "p"
        private const val SPACE = "[\\s\\u00a0\\u202f]?"

        /** The half of the day beside an hour: "am", "p. m.". */
        const val HALF = "$SPACE([ap])\\.?${SPACE}m\\b"

        // No part of a longer number, of a date ("8/12") or of a decimal ("2.5").
        private val WRITTEN = Regex("(?<![\\d/]|\\d[.,:])(\\d{1,2})(?:([:.h])([0-5]\\d))?(?!\\d|[.,:/]\\d)(?:$HALF)?")
        private const val POINT = "."

        /** The times [text], folded, may write: any number that can be an hour. */
        fun allIn(text: String): List<TimeOfDay> = WRITTEN.findAll(text).mapNotNull { timeOf(it) }.toList()

        /** Those [text], folded, writes as only a clock does, "17:30" or "17h30": "8.12" may be a day. */
        fun clocksIn(text: String): List<TimeOfDay> = WRITTEN
            .findAll(text)
            .filter { it.groupValues[2] !in listOf("", POINT) }
            .mapNotNull { timeOf(it) }
            .toList()

        private fun timeOf(found: MatchResult): TimeOfDay? {
            val (written, _, minute, half) = found.destructured
            val hour = written.toInt()
            val isTwelve = hour in 1..HALF_DAY

            val hours = when {
                hour > HOURS -> return null
                isTwelve && half.isNotEmpty() -> setOf(hour % HALF_DAY + if (half == AFTERNOON) HALF_DAY else 0)
                isTwelve && !written.startsWith("0") -> setOf(hour, (hour + HALF_DAY) % HOURS)
                else -> setOf(hour % HOURS)
            }

            return TimeOfDay(hours, minute.toIntOrNull())
        }
    }
}
