package app.notekea.core.domain.time

import app.notekea.core.domain.StringPatterns
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.number
import kotlinx.datetime.plus
import kotlin.time.Clock

/**
 * [month] from 1 to 12, [day] from 1. A day that does not exist (31 April) counts on from its month's first day, as 1
 * May, so moving or comparing never fails; [isValid] tells.
 */
data class CalendarDate(
    val year: Int,
    val month: Int,
    val day: Int
) : Comparable<CalendarDate> {
    val isValid: Boolean
        get() = month in 1..MONTHS && day in 1..lengthOfMonth(year, month)

    /** Days since 1970-01-01 (negative before it). */
    val epochDay: Long
        get() = localDate.toEpochDays()

    /** 1 for Monday up to 7 for Sunday. */
    val dayOfWeek: Int
        get() = localDate.dayOfWeek.isoDayNumber

    /** From 1 (January 1st). */
    val dayOfYear: Int
        get() = localDate.dayOfYear

    /** The ISO week (1 to 53) and the year it belongs to, which differs from [year] around New Year. */
    val isoWeek: Pair<Int, Int>
        get() {
            val week = (dayOfYear - dayOfWeek + ISO_WEEK_SHIFT) / DAYS_IN_WEEK

            return when {
                week < 1 -> year - 1 to weeksIn(year - 1)
                week > weeksIn(year) -> year + 1 to 1
                else -> year to week
            }
        }

    /** `2026-11-22`, as dates are stored. */
    val iso: String
        get() {
            val paddedYear = year.toString().padStart(YEAR_DIGITS, StringPatterns.ZERO_CHAR)
            return "$paddedYear-${month.twoDigits()}-${day.twoDigits()}"
        }

    // Built directly for the days every month has, the cheap case comparisons and sorting go through.
    private val localDate: LocalDate
        get() {
            val isInEveryMonth = month in 1..MONTHS && day in 1..DAYS_IN_EVERY_MONTH
            if (isInEveryMonth) return LocalDate(year, month, day)

            val counted = DatePeriod(
                months = month - 1,
                days = day - 1
            )

            return LocalDate(year = year, month = 1, day = 1).plus(counted)
        }

    fun plusDays(days: Long): CalendarDate = of(
        localDate.plus(days, DateTimeUnit.DAY)
    )

    /** The same day [months] later, or the month's last day when it has no such day. */
    fun plusMonths(months: Long): CalendarDate = of(localDate.plus(months, DateTimeUnit.MONTH))

    override fun compareTo(other: CalendarDate): Int = epochDay.compareTo(other.epochDay)

    companion object {
        const val MONTHS = 12
        const val DAYS_IN_WEEK = 7

        /** `YYYY-MM-DD` as a regular expression, to build longer ones with. */
        const val ISO_PATTERN = "\\d{4}-\\d{2}-\\d{2}"

        /** A `YYYY-MM-DD` day anywhere in a text. */
        val ISO_DAY = Regex(ISO_PATTERN)

        /** A `YYYY-MM-DD` day that is no part of a longer run of digits and hyphens. */
        val ISO_DAY_ALONE = Regex("(?<![\\d-])$ISO_PATTERN(?![\\d-])")

        private const val DATE_PARTS = 3
        private const val YEAR_DIGITS = 4
        private const val DAYS_IN_EVERY_MONTH = 28
        private const val FEBRUARY = 2
        private const val FEBRUARY_LEAP_DAYS = 29
        private val DATE_PART = Regex("[0-9]+")
        private const val ISO_WEEK_SHIFT = 10
        private const val THURSDAY = 4
        private const val WEDNESDAY = 3
        private const val WEEKS_IN_LONG_YEAR = 53
        private const val WEEKS_IN_YEAR = 52

        /** The day it is now by [clock], in [calendar]'s zone. */
        fun today(calendar: LocalCalendar, clock: Clock): CalendarDate = calendar.momentOf(clock.now()).date

        /** Only a day written in full, as [iso] writes it (`2026-01-05`); null for anything else. */
        fun ofExactIso(text: String): CalendarDate? = if (ISO_DAY.matches(text)) ofIso(text) else null

        /** Null when [text] is no `YYYY-MM-DD` day; also reads parts not padded (`2026-1-5`). */
        fun ofIso(text: String): CalendarDate? {
            // Every part is digits alone: dropping the ones that were not would read "2026--11-22" and "2026-11-22-"
            // as days, and a sign "+2026-1-5" as one.
            val written = text.split(StringPatterns.HYPHEN)
            val isDigits = written.all { DATE_PART.matches(it) }
            if (written.size != DATE_PARTS || !isDigits) return null

            val parts = written.map {
                it.toIntOrNull() ?: return null
            }

            return CalendarDate(
                year = parts[0],
                month = parts[1],
                day = parts[2]
            ).takeIf { it.isValid }
        }

        fun lengthOfMonth(year: Int, month: Int): Int = YearMonth(year, month).numberOfDays

        private fun of(date: LocalDate): CalendarDate = CalendarDate(
            date.year,
            date.month.number,
            date.day
        )

        /** 53 when it starts on a Thursday, or on a Wednesday in a leap year. */
        private fun weeksIn(year: Int): Int {
            val firstDay = CalendarDate(year, 1, 1).dayOfWeek
            val isLeap = lengthOfMonth(year = year, month = FEBRUARY) == FEBRUARY_LEAP_DAYS
            val isLong = firstDay == THURSDAY || (firstDay == WEDNESDAY && isLeap)
            return if (isLong) WEEKS_IN_LONG_YEAR else WEEKS_IN_YEAR
        }
    }
}
