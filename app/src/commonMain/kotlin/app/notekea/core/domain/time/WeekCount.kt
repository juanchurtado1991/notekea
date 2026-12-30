package app.notekea.core.domain.time

enum class WeekCount(private val firstDay: Int, private val leastDays: Int) {
    ISO(1, 4),

    ENGLISH(7, 1);

    internal val decidingDay: Int get() = CalendarDate.DAYS_IN_WEEK - leastDays

    fun dayIndexOf(date: CalendarDate): Int = (date.dayOfWeek - firstDay).mod(CalendarDate.DAYS_IN_WEEK)
}
