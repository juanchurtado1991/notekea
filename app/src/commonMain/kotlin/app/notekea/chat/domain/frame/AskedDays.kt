package app.notekea.chat.domain.frame

import app.notekea.chat.domain.tools.app.DatePhrases
import app.notekea.core.domain.StringPatterns
import app.notekea.core.domain.time.CalendarDate

/**
 * The days the words [said] for a thing tell it by, asked on [today] (`2026-12-22`): "yesterday's meeting", "the
 * december session". Never those the rest of the request names: "the meeting", moved to Friday, is told by none.
 */
internal class AskedDays(private val said: String, private val today: String?) {
    private val day = today?.let { CalendarDate.ofIso(it) }

    // A day counted from one it names ("five weeks after January 15") is not told by that one, nor by its month.
    private val isCounted = DatePhrases.isCountedOn(said, day)
    private val spans = if (isCounted) emptyList() else DatePhrases.spansOf(said, day)

    // A month alone is any year's: "the december session" of a log that spans two.
    private val months = if (isCounted || spans.isNotEmpty()) emptySet() else DatePhrases.monthsOf(said)

    /** Whether what tells the thing is one day, of a week or of the calendar, and no month nor longer period. */
    val isOfOneDay: Boolean = spans.isNotEmpty() && spans.all { it.start == it.endInclusive }

    private val isTold = spans.isNotEmpty() || months.isNotEmpty()

    /** The words that tell the days: those without which others are told, or none ("yesterday's checkup"). */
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

    /** Whether every one of [texts] writes a date and none the one the thing is told by: it is none of them. */
    fun isOfNone(texts: List<String>): Boolean = isTold && texts.all { text ->
        CalendarDate.ISO_DAY_ALONE.containsMatchIn(text) && !isWrittenIn(text)
    }

    /** Whether [text] writes a date of the day, the month or the period the thing is told by. */
    fun isWrittenIn(text: String): Boolean = CalendarDate.ISO_DAY_ALONE
        .findAll(input = text)
        .mapNotNull { CalendarDate.ofIso(it.value) }
        .any { day -> day.month in months || spans.any { day in it } }
}
