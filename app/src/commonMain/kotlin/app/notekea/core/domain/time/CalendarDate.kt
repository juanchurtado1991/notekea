package app.notekea.core.domain.time

import app.notekea.core.domain.StringPatterns
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.number
import kotlinx.datetime.plus
import kotlin.time.Clock

/**
 * A day without a time or a time zone, what a daily note is named after; [isValid] says whether it is a real day.
 * The arithmetic is kotlinx-datetime's; a day that does not exist (31 April, read from a note) is counted on from
 * its month's first day, as 1 May, so moving or comparing it never fails.
 */
data class CalendarDate(
    val year: Int,
    val month: Int,
    val day: Int
) : Comparable<CalendarDate> {
    val isValid: Boolean
        get() = month in 1..MONTHS && day in 1..lengthOfMonth(year = year, month = month)

    /** Days since 1970-01-01 (negative before it). */
    val epochDay: Long
        get() = localDate.toEpochDays()

    /** The ISO day of the week: 1 for Monday up to 7 for Sunday. */
    val dayOfWeek: Int
        get() = localDate.dayOfWeek.isoDayNumber

    /** The day's place in its year, from 1 (January 1st). */
    val dayOfYear: Int
        get() = localDate.dayOfYear

    /** The ISO week (1 to 53) and the year it belongs to, which differs from [year] around New Year. */
    val isoWeek: Pair<Int, Int>
        get() {
            val week = (dayOfYear - dayOfWeek + ISO_WEEK_SHIFT) / DAYS_IN_WEEK

            return when {
                week < 1 -> year - 1 to weeksIn(year = year - 1)
                week > weeksIn(year = year) -> year + 1 to 1
                else -> year to week
            }
        }

    /** The day as ISO 8601 writes it, `2026-11-22`: how notes, file names and the model read a date. */
    val iso: String
        get() = "$year-${twoDigits(value = month)}-${twoDigits(value = day)}"

    private val localDate: LocalDate
        get() = LocalDate(year = year, month = 1, day = 1)
            .plus(
                value = month - 1,
                unit = DateTimeUnit.MONTH
            )
            .plus(
                value = day - 1,
                unit = DateTimeUnit.DAY
            )

    fun plusDays(days: Long): CalendarDate = of(
        date = localDate.plus(value = days, unit = DateTimeUnit.DAY)
    )

    /** The same day [months] later, or the month's last day when it has no such day (31 January, a month on). */
    fun plusMonths(months: Long): CalendarDate =
        of(date = localDate.plus(value = months, unit = DateTimeUnit.MONTH))

    override fun compareTo(other: CalendarDate): Int = epochDay.compareTo(other = other.epochDay)

    companion object {
        const val MONTHS = 12
        const val DAYS_IN_WEEK = 7
        private const val DATE_PARTS = 3
        private const val DAYS_IN_LEAP_YEAR = 366
        private const val ISO_WEEK_SHIFT = 10
        private const val LAST_DAY_OF_YEAR = 31
        private const val THURSDAY = 4
        private const val WEDNESDAY = 3
        private const val WEEKS_IN_LONG_YEAR = 53
        private const val WEEKS_IN_YEAR = 52

        /** The day it is now where the user is: [clock]'s now on [localCalendar]. */
        fun today(
            localCalendar: LocalCalendar,
            clock: Clock
        ): CalendarDate = localCalendar.momentOf(instant = clock.now()).date

        /** The day [text] writes as year, month and day joined by hyphens (`2026-11-22`); null when it is no day. */
        fun ofIso(text: String): CalendarDate? {
            val parts = text
                .split(StringPatterns.HYPHEN)
                .mapNotNull { it.toIntOrNull() }

            if (parts.size != DATE_PARTS) return null

            return CalendarDate(
                year = parts[0],
                month = parts[1],
                day = parts[2]
            ).takeIf { it.isValid }
        }

        /** The day [epochDay] days after 1970-01-01. */
        fun ofEpochDay(epochDay: Long): CalendarDate =
            of(date = LocalDate.fromEpochDays(epochDays = epochDay))

        /** How many days [month] (1 to 12) of [year] has. */
        fun lengthOfMonth(year: Int, month: Int): Int =
            YearMonth(year = year, month = month).numberOfDays

        private fun of(date: LocalDate): CalendarDate = CalendarDate(
            year = date.year,
            month = date.month.number,
            day = date.day
        )

        private fun twoDigits(value: Int): String = value.toString().padStart(
            length = 2,
            padChar = StringPatterns.ZERO_CHAR
        )

        /** How many ISO weeks [year] has: 53 when it starts on a Thursday, or on a Wednesday in a leap year. */
        private fun weeksIn(year: Int): Int {
            val firstDay = CalendarDate(year = year, month = 1, day = 1).dayOfWeek
            val lastDay = CalendarDate(year = year, month = MONTHS, day = LAST_DAY_OF_YEAR)

            val isLong = firstDay == THURSDAY ||
                (firstDay == WEDNESDAY && lastDay.dayOfYear == DAYS_IN_LEAP_YEAR)

            return if (isLong) WEEKS_IN_LONG_YEAR else WEEKS_IN_YEAR
        }
    }
}
