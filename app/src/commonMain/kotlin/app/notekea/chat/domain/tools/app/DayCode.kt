package app.notekea.chat.domain.tools.app

import app.notekea.core.domain.time.CalendarDate
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.Month

/**
 * A day, a month or a period as the model writes it, the same in every language ([HOW]): the model translates the
 * person's words into a code, and the app alone counts on the calendar.
 */
internal object DayCode {
    /** What the model is told of the codes, once in each prompt that asks for one. */
    const val HOW = "a code that puts the person's words as they are, never a date you worked out: 2026-03-25, 03-25 " +
        "(month-day, no year said), 2026-03 (a month), --03 (a month, no year said), today, +1d (tomorrow), -2w, " +
        "+3m (3 months, not minutes), +1y, tue (the coming Tuesday), +1tue (next week's), -1tue (the last one), " +
        "week, month or year (this one), +1week (the next), -1month (the last), 2026-03-25-1w (a week before that day)"

    /** Said of [code] when it is no day the calendar has. */
    fun unread(code: String): String = "I cannot tell which day $code is. Write it as $HOW."

    /** The most characters a code takes. */
    const val LONGEST = "2026-03-05-1000d"

    private const val TODAY = "today"
    private const val WEEK = "week"
    private const val MONTH = "month"
    private const val YEAR = "year"
    private const val NAME_CHARS = 3
    private const val DAYS = "d"
    private const val WEEKS = "w"
    private const val MONTHS = "m"
    private const val OR = "|"
    private const val LAST_DAY_OF_YEAR = 31
    private const val DAYS_IN_WEEK = CalendarDate.DAYS_IN_WEEK.toLong()

    private val WEEKDAY_CODES = DayOfWeek.entries.map { codeOf(it.name) }
    private val MONTH_CODES = Month.entries.map { codeOf(it.name) }

    private const val WHOLE = "[0-9]{4}-[0-9]{2}-[0-9]{2}"
    private const val MONTH_DAY = "[0-9]{2}-[0-9]{2}"
    private const val YEAR_MONTH = "[0-9]{4}-[0-9]{2}"

    // A month by its number, as its name may be a weekday's in another language: "mar" is Tuesday in Spanish.
    private const val NO_YEAR = "--"
    private const val MONTH_ALONE = "$NO_YEAR[0-9]{2}"
    private const val COUNT = "[+-][0-9]{1,4}"
    private const val MOVED = "$COUNT[dwmy]"
    private const val BESIDE = "([+-]1)?"
    private val WEEKDAY = "$BESIDE(${WEEKDAY_CODES.joinToString(OR)})"
    private const val PERIOD = "$BESIDE($WEEK|$MONTH|$YEAR)"

    // Only what llama.cpp turns into a grammar: classes, groups and counts, no \\d nor (?:.
    private val PATTERN = "(($TODAY|$WHOLE|$MONTH_DAY|$WEEKDAY)($MOVED)?|$MOVED|$PERIOD|$YEAR_MONTH|" +
        "$MONTH_ALONE|${MONTH_CODES.joinToString(OR)})"

    /** The JSON schema of a code. */
    val SCHEMA = "{\"type\":\"string\",\"pattern\":\"^$PATTERN$\"}"

    /** [SCHEMA], or empty: a model that opens a field it has no day for closes it, and makes no day up. */
    val OPTIONAL_SCHEMA = "{\"type\":\"string\",\"pattern\":\"^($PATTERN)?$\"}"

    private val CODE = Regex(PATTERN)
    private val MOVED_END = Regex("($COUNT)([dwmy])$")
    private val WEEKDAY_CODE = Regex(WEEKDAY)
    private val PERIOD_CODE = Regex(PERIOD)
    private val MONTH_CODE = Regex("($YEAR_MONTH|$MONTH_ALONE)")
    private val YEARLESS = Regex("$MONTH_DAY($MOVED)?|$MONTH_ALONE|${MONTH_CODES.joinToString(OR)}")

    fun isCode(text: String): Boolean = CODE.matches(text)

    /** The month [code] names by itself, with its year or without, January as 1; null when it names no month. */
    fun monthIn(code: String): Int? = if (code in MONTH_CODES) {
        MONTH_CODES.indexOf(code) + 1
    } else {
        code
            .takeIf { MONTH_CODE.matches(it) }
            ?.substringAfterLast('-')
            ?.toInt()
            ?.takeIf { it in 1..CalendarDate.MONTHS }
    }

    /** Whether [code] names a day or a month and not its year, which [YearlessDay] settles. */
    fun isYearless(code: String): Boolean = YEARLESS.matches(code)

    /** What [code] names counted from [today], in its year when it says none; null when it is no code or no day. */
    fun of(code: String, today: CalendarDate?): DaySpan? {
        if (!isCode(code)) return null

        return monthOf(code, today) ?: today?.let { periodOf(code, it) } ?: dayOf(code, today)?.let { DaySpan(it, it) }
    }

    /** [date] as `2026-11-20 (Friday)`. */
    fun written(date: CalendarDate): String {
        val name = DayOfWeek.entries[date.dayOfWeek - 1].name
        return "${date.iso} (${name.take(1)}${name.drop(1).lowercase()})"
    }

    private fun codeOf(name: String): String = name.take(NAME_CHARS).lowercase()

    private fun monthOf(code: String, today: CalendarDate?): DaySpan? {
        val month = monthIn(code) ?: return null
        val isNamed = code.startsWith(NO_YEAR) || code in MONTH_CODES
        val year = if (isNamed) today?.year else code.substringBefore('-').toInt()

        return year?.let { DaySpan.ofMonth(it, month) }
    }

    private fun periodOf(code: String, today: CalendarDate): DaySpan? {
        val (beside, period) = PERIOD_CODE.matchEntire(code)?.destructured ?: return null
        val count = beside.ifEmpty { "0" }.toLong()

        return when (period) {
            WEEK -> {
                val monday = mondayOf(today).plusDays(count * DAYS_IN_WEEK)
                DaySpan(monday, monday.plusDays(DAYS_IN_WEEK - 1))
            }

            MONTH -> {
                val day = today.plusMonths(count)
                DaySpan.ofMonth(day.year, day.month)
            }

            else -> {
                val year = today.year + count.toInt()
                DaySpan(CalendarDate(year, 1, 1), CalendarDate(year, CalendarDate.MONTHS, LAST_DAY_OF_YEAR))
            }
        }
    }

    private fun dayOf(code: String, today: CalendarDate?): CalendarDate? {
        val moved = MOVED_END.find(code) ?: return namedOf(code, today)
        val from = namedOf(code.removeSuffix(moved.value).ifEmpty { TODAY }, today) ?: return null
        val count = moved.groupValues[1].toLong()

        return when (moved.groupValues[2]) {
            DAYS -> from.plusDays(count)
            WEEKS -> from.plusDays(count * DAYS_IN_WEEK)
            MONTHS -> from.plusMonths(count)
            else -> from.plusMonths(count * CalendarDate.MONTHS)
        }
    }

    private fun namedOf(code: String, today: CalendarDate?): CalendarDate? {
        val whole = CalendarDate.ofExactIso(code)
        if (whole != null || today == null) return whole

        val weekday = WEEKDAY_CODE.matchEntire(code)

        return when {
            code == TODAY -> today
            weekday != null -> weekdayOf(weekday.groupValues[2], weekday.groupValues[1], today)
            else -> CalendarDate.ofIso("${today.year}-$code")
        }
    }

    // The coming one is never today itself, nor is the last one.
    private fun weekdayOf(name: String, beside: String, today: CalendarDate): CalendarDate {
        val inWeek = mondayOf(today).plusDays(WEEKDAY_CODES.indexOf(name).toLong())

        return when {
            beside.startsWith('+') -> inWeek.plusDays(DAYS_IN_WEEK)
            beside.startsWith('-') -> if (inWeek < today) inWeek else inWeek.plusDays(-DAYS_IN_WEEK)
            else -> if (inWeek > today) inWeek else inWeek.plusDays(DAYS_IN_WEEK)
        }
    }

    private fun mondayOf(day: CalendarDate): CalendarDate = day.plusDays(1L - day.dayOfWeek)
}
