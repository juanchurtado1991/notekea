package app.notekea.feature.chat.domain.tools.app

import app.notekea.core.common.time.CalendarDate

internal object YearlessDay {
    private const val HALF_YEAR = 183
    private const val YEAR_MONTHS = CalendarDate.MONTHS.toLong()
    private val YEAR = Regex("\\b(19|20)\\d{2}\\b")

    fun aheadOf(phrase: String, today: CalendarDate): CalendarDate? = DatePhrases
        .whole(phrase, today)
        ?.let { ahead(it, phrase, today) }

    fun ahead(day: CalendarDate, said: String, today: CalendarDate): CalendarDate {
        val isNext = isYearless(day, said) && today.epochDay - day.epochDay > HALF_YEAR
        return if (isNext) day.plusMonths(YEAR_MONTHS) else day
    }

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

    fun otherOf(day: CalendarDate, said: String, today: CalendarDate): CalendarDate? = when {
        !isYearless(day, said) -> null
        day < today -> day.plusMonths(YEAR_MONTHS)
        day.epochDay - today.epochDay > HALF_YEAR -> day.plusMonths(-YEAR_MONTHS)
        else -> null
    }

    fun isYearless(day: CalendarDate, said: String): Boolean =
        day.month in DatePhrases.monthsOf(said) && !YEAR.containsMatchIn(said)
}
