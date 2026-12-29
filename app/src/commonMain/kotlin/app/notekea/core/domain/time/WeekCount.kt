package app.notekea.core.domain.time

/**
 * How weeks are numbered: they start on [firstDay] (1 for Monday), and the first of a year has at least [leastDays] of
 * its days.
 */
enum class WeekCount(private val firstDay: Int, private val leastDays: Int) {
    ISO(1, 4),

    /** Moment.js's in English: from Sunday, the first week the one with January 1st. */
    ENGLISH(7, 1);

    /** The place in its week, from 0, of the day whose year is the week's. */
    internal val decidingDay: Int get() = CalendarDate.DAYS_IN_WEEK - leastDays

    /** The place of [date] in its week, from 0. */
    fun dayIndexOf(date: CalendarDate): Int = (date.dayOfWeek - firstDay).mod(CalendarDate.DAYS_IN_WEEK)
}
