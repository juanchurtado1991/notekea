package app.notekea.chat.domain.tools.app

import app.notekea.core.domain.time.CalendarDate

/**
 * The year a day said with its month and no year ("January 15") is meant in. [DatePhrases] reads it in this year;
 * what looks ahead, the start of a span and what may look either way each settle it here.
 */
internal object YearlessDay {
    private const val HALF_YEAR = 183
    private const val YEAR_MONTHS = CalendarDate.MONTHS.toLong()
    private val YEAR = Regex("\\b(19|20)\\d{2}\\b")

    /** The day [phrase] names for what is to come. */
    fun aheadOf(phrase: String, today: CalendarDate): CalendarDate? = DatePhrases
        .of(phrase, today)
        ?.let { ahead(it, phrase, today) }

    /** [day], as [said] names it, for what is to come: over half a year past, it is the next year's. */
    fun ahead(day: CalendarDate, said: String, today: CalendarDate): CalendarDate {
        val isNext = isYearless(day, said) && today.epochDay - day.epochDay > HALF_YEAR
        return if (isNext) day.plusMonths(YEAR_MONTHS) else day
    }

    /** The day [phrase] names as the start of a span up to [end]: the last one before it, or a little after it. */
    fun startOf(phrase: String, end: CalendarDate, today: CalendarDate): CalendarDate? {
        val day = DatePhrases.of(phrase, today) ?: return null
        if (!isYearless(day, phrase)) return day

        val next = day.plusMonths(YEAR_MONTHS)

        return when {
            next <= end -> next
            day.epochDay - end.epochDay > HALF_YEAR -> day.plusMonths(-YEAR_MONTHS)
            else -> day
        }
    }

    /** The same day of the year before or after, when it is closer to [today] than [day], as [said] names it, is. */
    fun closerOf(day: CalendarDate, said: String, today: CalendarDate): CalendarDate? {
        val away = day.epochDay - today.epochDay

        return when {
            !isYearless(day, said) -> null
            away > HALF_YEAR -> day.plusMonths(-YEAR_MONTHS)
            away < -HALF_YEAR -> day.plusMonths(YEAR_MONTHS)
            else -> null
        }
    }

    fun isYearless(day: CalendarDate, said: String): Boolean =
        day.month in DatePhrases.monthsOf(said) && !YEAR.containsMatchIn(said)
}
