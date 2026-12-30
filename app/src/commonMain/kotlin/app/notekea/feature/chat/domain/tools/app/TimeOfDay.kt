package app.notekea.feature.chat.domain.tools.app

internal class TimeOfDay private constructor(private val hours: Set<Int>, private val minute: Int?) {
    fun isKeptBy(written: TimeOfDay): Boolean {
        val isSame = hours.any { it in written.hours } && (minute ?: 0) == (written.minute ?: 0)
        return isSame || (minute == null && written.isBeside(hours))
    }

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

        const val HALF = "$SPACE([ap])\\.?${SPACE}m\\b"

        private val WRITTEN = Regex("(?<![\\d/]|\\d[.,:])(\\d{1,2})(?:([:.h])([0-5]\\d))?(?!\\d|[.,:/]\\d)(?:$HALF)?")
        private const val POINT = "."

        fun allIn(text: String): List<TimeOfDay> = WRITTEN.findAll(text).mapNotNull { timeOf(it) }.toList()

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
