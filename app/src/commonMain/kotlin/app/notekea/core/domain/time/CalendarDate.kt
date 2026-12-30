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

/** Month and day count from 1; a nonexistent day counts on (31 April is 1 May), isValid tells. */
data class CalendarDate(
    val year: Int,
    val month: Int,
    val day: Int
) : Comparable<CalendarDate> {
    val isValid: Boolean
        get() = month in 1..MONTHS && day in 1..lengthOfMonth(year, month)

    val epochDay: Long
        get() = localDate.toEpochDays()

    val dayOfWeek: Int
        get() = localDate.dayOfWeek.isoDayNumber

    val dayOfYear: Int
        get() = localDate.dayOfYear

    fun weekIn(count: WeekCount): Pair<Int, Int> {
        val deciding = plusDays(count.decidingDay - count.dayIndexOf(this).toLong())
        return deciding.year to (deciding.dayOfYear - 1) / DAYS_IN_WEEK + 1
    }

    val iso: String
        get() {
            val paddedYear = year.toString().padStart(YEAR_DIGITS, StringPatterns.ZERO_CHAR)
            return "$paddedYear-${month.twoDigits()}-${day.twoDigits()}"
        }

    private val localDate: LocalDate
        get() {
            val isInEveryMonth = month in 1..MONTHS && day in 1..DAYS_IN_EVERY_MONTH
            if (isInEveryMonth) return LocalDate(year, month, day)

            val counted = DatePeriod(months = month - 1, days = day - 1)

            return LocalDate(year = year, month = 1, day = 1).plus(counted)
        }

    fun plusDays(days: Long): CalendarDate = of(localDate.plus(days, DateTimeUnit.DAY))

    fun plusMonths(months: Long): CalendarDate = of(localDate.plus(months, DateTimeUnit.MONTH))

    override fun compareTo(other: CalendarDate): Int = epochDay.compareTo(other.epochDay)

    companion object {
        const val MONTHS = 12
        const val DAYS_IN_WEEK = 7

        const val ISO_PATTERN = "\\d{4}-\\d{2}-\\d{2}"

        val ISO_DAY = Regex(ISO_PATTERN)

        val ISO_DAY_ALONE = Regex("(?<![\\d-])$ISO_PATTERN(?![\\d-])")

        private const val DATE_PARTS = 3
        private const val YEAR_DIGITS = 4
        private const val DAYS_IN_EVERY_MONTH = 28
        private val DATE_PART = Regex("[0-9]+")

        fun today(calendar: LocalCalendar, clock: Clock): CalendarDate = calendar.momentOf(clock.now()).date

        fun ofExactIso(text: String): CalendarDate? = if (ISO_DAY.matches(text)) ofIso(text) else null

        fun ofIso(text: String): CalendarDate? {
            // Every part must be digits only, or "2026--11-22", "2026-11-22-" and "+2026-1-5" would read as days.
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
    }
}
