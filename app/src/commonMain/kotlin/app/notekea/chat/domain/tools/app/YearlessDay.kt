package app.notekea.chat.domain.tools.app

import app.notekea.core.domain.time.CalendarDate

/**
 * The year a day said with its month and no year ("January 15") is meant in. [DatePhrases] reads it in this year;
 * what looks ahead, the start of a span and what may look either way each settle it here.
 */
internal object YearlessDay {
    // Past half a year away, the same day of the year before or after is the closer one.
    private const val HALF_YEAR = 183
    private const val YEAR_MONTHS = CalendarDate.MONTHS.toLong()
    private val YEAR = Regex("\\b(19|20)\\d{2}\\b")

    /** The day [phrase], given to a tool, names for what is to come. */
    fun aheadOf(phrase: String, today: CalendarDate): CalendarDate? = DatePhrases
        .whole(phrase, today)
        ?.let { ahead(it, phrase, today) }

    /** [day], as [said] names it, for what is to come: over half a year past, it is the next year's. */
    fun ahead(day: CalendarDate, said: String, today: CalendarDate): CalendarDate {
        val isNext = isYearless(day, said) && today.epochDay - day.epochDay > HALF_YEAR
        return if (isNext) day.plusMonths(YEAR_MONTHS) else day
    }

    /** The day [phrase] names as the start of a span up to [end]: the last one that is not after it. */
    fun startOf(phrase: String, end: CalendarDate, today: CalendarDate): CalendarDate? {
        val day = DatePhrases.whole(phrase, today) ?: return null
        if (!isYearless(day, phrase)) return day

        val next = day.plusMonths(YEAR_MONTHS)

        return when {
            next <= end -> next
            day > end -> day.plusMonths(-YEAR_MONTHS)
            else -> day
        }
    }

    /**
     * The other day [said] may mean, when it names [day] with no year: the next one when it is past, and the last one
     * when that is closer to [today].
     */
    fun otherOf(day: CalendarDate, said: String, today: CalendarDate): CalendarDate? = when {
        !isYearless(day, said) -> null
        today.epochDay - day.epochDay > HALF_YEAR -> day.plusMonths(YEAR_MONTHS)
        day.epochDay - today.epochDay > HALF_YEAR -> day.plusMonths(-YEAR_MONTHS)
        else -> null
    }

    fun isYearless(day: CalendarDate, said: String): Boolean =
        day.month in DatePhrases.monthsOf(said) && !YEAR.containsMatchIn(said)
}
