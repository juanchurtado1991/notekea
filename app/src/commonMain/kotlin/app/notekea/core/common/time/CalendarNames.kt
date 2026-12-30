package app.notekea.core.common.time

import app.notekea.core.common.StringPatterns

data class CalendarNames(
    val months: List<String>,
    val shortMonths: List<String>,
    val weekdays: List<String>,
    val shortWeekdays: List<String>,
    val ordinals: List<String>?,
    val zero: Char = StringPatterns.ZERO_CHAR
) {
    fun spellings(): List<CalendarNames> {
        val shortest = copy(
            shortMonths = months.map { it.take(SHORT_NAME_LENGTH) },
            shortWeekdays = weekdays.map { it.take(SHORT_NAME_LENGTH) }
        )

        return listOf(this, shortened { it.removeSuffix(DOT) }, dotted(), shortest, shortest.dotted())
            .filter { it.isUnmistakable }
            .distinct()
    }

    private val isUnmistakable: Boolean
        get() = shortMonths.distinct().size == shortMonths.size && shortWeekdays.distinct().size == shortWeekdays.size

    private fun dotted(): CalendarNames = shortened { it.removeSuffix(DOT) + DOT }

    private fun shortened(shorten: (String) -> String): CalendarNames = copy(
        shortMonths = shortMonths.map(shorten),
        shortWeekdays = shortWeekdays.map(shorten)
    )

    companion object {
        const val DAYS_IN_LONGEST_MONTH = 31
        private const val DOT = "."
        private const val ND = "nd"
        private const val RD = "rd"
        private const val SHORT_NAME_LENGTH = 3
        private const val ST = "st"
        private const val TEN = 10
        private const val TH = "th"
        private const val THREE = 3
        private val TEENS = 11..13

        private val ENGLISH_MONTHS = listOf(
            "January",
            "February",
            "March",
            "April",
            "May",
            "June",
            "July",
            "August",
            "September",
            "October",
            "November",
            "December"
        )

        private val ENGLISH_WEEKDAYS =
            listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")

        val ENGLISH = CalendarNames(
            ENGLISH_MONTHS,
            ENGLISH_MONTHS.map { it.take(SHORT_NAME_LENGTH) },
            ENGLISH_WEEKDAYS,
            ENGLISH_WEEKDAYS.map { it.take(SHORT_NAME_LENGTH) },
            (1..DAYS_IN_LONGEST_MONTH).map { it.toString() + englishSuffix(it) }
        )

        private fun englishSuffix(day: Int): String = when {
            day in TEENS -> TH
            day % TEN == 1 -> ST
            day % TEN == 2 -> ND
            day % TEN == THREE -> RD
            else -> TH
        }
    }
}
