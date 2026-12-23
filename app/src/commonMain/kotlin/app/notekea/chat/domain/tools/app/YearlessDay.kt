package app.notekea.chat.domain.tools.app

import app.notekea.core.domain.time.CalendarDate

/**
 * The year a code with none ("01-15") is meant in. [DayCode] reads it in this year; what looks ahead, the start of a
 * span and what may look either way each settle it here.
 */
internal object YearlessDay {
    private const val HALF_YEAR = 183
    private const val YEAR_MONTHS = CalendarDate.MONTHS.toLong()

    /** What [code] names for what is to come: over half a year past, it is the next year's. */
    fun aheadOf(code: String, today: CalendarDate): DaySpan? {
        val span = DayCode.of(code, today) ?: return null
        val isNext = DayCode.isYearless(code) && isLongPast(span.last, today)

        return if (isNext) beside(code, today, YEAR_MONTHS) else span
    }

    /** [day], read from a code with no year, for what is to come. */
    fun ahead(day: CalendarDate, today: CalendarDate): CalendarDate =
        if (isLongPast(day, today)) day.plusMonths(YEAR_MONTHS) else day

    /** What [code] names as the start of a span up to [end]: the last one that does not start after it. */
    fun startOf(code: String, end: CalendarDate, today: CalendarDate): DaySpan? {
        val span = DayCode.of(code, today) ?: return null
        if (!DayCode.isYearless(code)) return span

        return listOfNotNull(beside(code, today, YEAR_MONTHS), span).firstOrNull { it.first <= end }
            ?: beside(code, today, -YEAR_MONTHS)
    }

    /** The one of the year before or after, when it is closer to [today] than what [code] names in this year. */
    fun closerOf(code: String, today: CalendarDate): DaySpan? {
        if (!DayCode.isYearless(code)) return null
        val away = (DayCode.of(code, today) ?: return null).first.epochDay - today.epochDay

        return when {
            away > HALF_YEAR -> beside(code, today, -YEAR_MONTHS)
            away < -HALF_YEAR -> beside(code, today, YEAR_MONTHS)
            else -> null
        }
    }

    private fun isLongPast(day: CalendarDate, today: CalendarDate): Boolean = today.epochDay - day.epochDay > HALF_YEAR

    private fun beside(code: String, today: CalendarDate, months: Long): DaySpan? =
        DayCode.of(code, today.plusMonths(months))
}
