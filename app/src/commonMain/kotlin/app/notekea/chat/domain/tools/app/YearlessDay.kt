package app.notekea.chat.domain.tools.app

import app.notekea.core.domain.time.CalendarDate
import kotlin.math.abs

/**
 * The year a code with none ("01-15") is meant in. [DayCode] reads it in this year; what looks ahead, the start of a
 * span and what may look either way each settle it here.
 */
internal object YearlessDay {
    private const val HALF_YEAR = 183
    private const val YEAR_MONTHS = CalendarDate.MONTHS.toLong()

    // The most years from one 29 February to the next, over a century that is no leap year.
    private const val LEAP_GAP = 8

    /** What [code] names in this year, or the one to come when this year has no such day (29 February). */
    fun of(code: String, today: CalendarDate): DaySpan? = DayCode.of(code, today) ?: aheadOf(code, today)

    /** What [code] names for what is to come: over half a year past, it is the next one's. */
    fun aheadOf(code: String, today: CalendarDate): DaySpan? {
        if (!DayCode.isYearless(code)) return DayCode.of(code, today)
        return inYears(code, today, 0..LEAP_GAP).firstOrNull { !isLongPast(it.last, today) }
    }

    /** [day], read from a code with no year, for what is to come. */
    fun ahead(day: CalendarDate, today: CalendarDate): CalendarDate =
        if (isLongPast(day, today)) day.plusMonths(YEAR_MONTHS) else day

    /** What [code] names as the start of a span up to [end]: the last one that does not start after it. */
    fun startOf(code: String, end: CalendarDate, today: CalendarDate): DaySpan? {
        if (!DayCode.isYearless(code)) return DayCode.of(code, today)
        val latest = minOf(end.year - today.year, 0) + 1

        return inYears(code, today, latest downTo latest - LEAP_GAP - 1).firstOrNull { it.first <= end }
    }

    /** The one of another year, when it is closer to [today] than the one [of] gives for [code]. */
    fun closerOf(code: String, today: CalendarDate): DaySpan? {
        val named = of(code, today)?.takeIf { DayCode.isYearless(code) } ?: return null
        if (awayOf(named, today) <= HALF_YEAR) return null

        return inYears(code, today, -LEAP_GAP..LEAP_GAP)
            .minByOrNull { awayOf(it, today) }
            ?.takeIf { it != named }
    }

    private fun awayOf(span: DaySpan, today: CalendarDate): Long = abs(span.first.epochDay - today.epochDay)

    private fun isLongPast(day: CalendarDate, today: CalendarDate): Boolean = today.epochDay - day.epochDay > HALF_YEAR

    // What [code] names in each year that has it, [years] counted from this one.
    private fun inYears(code: String, today: CalendarDate, years: IntProgression): Sequence<DaySpan> = years
        .asSequence()
        .mapNotNull { DayCode.of(code, today.plusMonths(it * YEAR_MONTHS)) }
}
