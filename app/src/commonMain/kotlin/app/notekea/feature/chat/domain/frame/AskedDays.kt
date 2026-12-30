package app.notekea.feature.chat.domain.frame

import app.notekea.core.common.StringPatterns
import app.notekea.core.common.time.CalendarDate
import app.notekea.feature.chat.domain.tools.app.DatePhrases

internal class AskedDays(
    private val said: String,
    private val phrases: DatePhrases,
    private val today: String?
) {
    private val day = today?.let { CalendarDate.ofIso(it) }

    private val isCounted = phrases.isCountedOn(said, day)
    private val spans = if (isCounted) emptyList() else phrases.spansOf(said, day)

    private val months = if (isCounted || spans.isNotEmpty()) emptySet() else phrases.monthsOf(said)

    private val isTold = spans.isNotEmpty() || months.isNotEmpty()

    val words: String
        get() {
            val all = said.split(StringPatterns.WHITESPACE)

            return all
                .filterIndexed { index, _ ->
                    val rest = all.take(index) + all.drop(index + 1)
                    !isSame(AskedDays(rest.joinToString(" "), phrases, today))
                }.joinToString(" ")
        }

    private fun isSame(other: AskedDays): Boolean = spans == other.spans && months == other.months

    fun isOfNone(texts: List<String>): Boolean = isTold && texts.all { text ->
        CalendarDate.ISO_DAY_ALONE.containsMatchIn(text) && !isWrittenIn(text)
    }

    fun isWrittenIn(text: String): Boolean = CalendarDate.ISO_DAY_ALONE
        .findAll(input = text)
        .mapNotNull { CalendarDate.ofIso(it.value) }
        .any { day -> day.month in months || spans.any { day in it } }
}
