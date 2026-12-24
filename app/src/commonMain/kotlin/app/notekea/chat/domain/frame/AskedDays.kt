package app.notekea.chat.domain.frame

import app.notekea.chat.domain.tools.app.DayCode
import app.notekea.core.domain.time.CalendarDate

/**
 * The day a request is made on, [today] as `2026-12-22`, and the [named] ones it names, as codes (`DayCode`), by the
 * words [said] ("yesterday's").
 */
data class AskedDays(val today: String?, val named: List<String> = emptyList(), val said: String = "") {
    /** Whether the words for a [thing] tell it by a day: "yesterday's meeting", never "the meeting", moved to Friday. */
    fun isIn(thing: String): Boolean {
        val days = FrameWords.of(said)
        return FrameWords.of(thing).any { FrameWords.holds(days, it) }
    }

    /** Whether [text] writes a date of a day, a month or a period the request names. */
    fun isWrittenIn(text: String): Boolean = CalendarDate.ISO_DAY_ALONE
        .findAll(input = text)
        .mapNotNull { CalendarDate.ofIso(it.value) }
        .any { day -> named.any { isOf(it, day) } }

    // A month is any year's: "the december session" of a log that spans two.
    private fun isOf(code: String, day: CalendarDate): Boolean {
        val month = DayCode.monthIn(code)
        if (month != null) return month == day.month

        val span = DayCode.of(code, today?.let { CalendarDate.ofIso(it) })
        return span != null && day in span
    }
}
