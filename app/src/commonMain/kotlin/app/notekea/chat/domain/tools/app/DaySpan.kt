package app.notekea.chat.domain.tools.app

import app.notekea.core.domain.time.CalendarDate

/** The days a [DayCode] names, from [first] to [last]: the same day twice for a day. */
internal data class DaySpan(val first: CalendarDate, val last: CalendarDate) {
    val isDay: Boolean get() = first == last

    /** The day it is; null for a week, a month or a year, which is no one day. */
    val day: CalendarDate? get() = first.takeIf { isDay }

    operator fun contains(day: CalendarDate): Boolean = day in first..last

    /** The span as the person is shown it, in no language: `2026-11-20`, or both of its ends. */
    val iso: String get() = if (isDay) first.iso else "${first.iso} – ${last.iso}"

    /** `2026-11-20 (Friday)`, or the first and the last day of a longer one. */
    fun written(): String = if (isDay) {
        DayCode.written(first)
    } else {
        "${DayCode.written(first)} to ${DayCode.written(last)}"
    }

    companion object {
        fun ofMonth(year: Int, month: Int): DaySpan = DaySpan(
            CalendarDate(year, month, 1),
            CalendarDate(year, month, CalendarDate.lengthOfMonth(year, month))
        )
    }
}
