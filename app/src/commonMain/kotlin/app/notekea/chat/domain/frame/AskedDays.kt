package app.notekea.chat.domain.frame

import app.notekea.chat.domain.tools.app.DatePhrases
import app.notekea.core.domain.StringPatterns
import app.notekea.core.domain.time.CalendarDate

internal class AskedDays(private val said: String, private val today: String?) {
    private val day = today?.let { CalendarDate.ofIso(it) }

    private val isCounted = DatePhrases.isCountedOn(said, day)
    private val spans = if (isCounted) emptyList() else DatePhrases.spansOf(said, day)

    private val months = if (isCounted || spans.isNotEmpty()) emptySet() else DatePhrases.monthsOf(said)

    private val isTold = spans.isNotEmpty() || months.isNotEmpty()

    val words: String
        get() {
            val all = said.split(StringPatterns.WHITESPACE)

            return all
                .filterIndexed { index, _ ->
                    val rest = all.take(index) + all.drop(index + 1)
                    !isSame(AskedDays(rest.joinToString(" "), today))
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
