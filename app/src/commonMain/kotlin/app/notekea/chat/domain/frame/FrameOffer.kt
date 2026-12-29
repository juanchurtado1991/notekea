package app.notekea.chat.domain.frame

import app.notekea.core.domain.time.CalendarDate
import kotlin.math.abs

/** What is offered to choose from when more fits than the person can be shown. */
internal object FrameOffer {
    // More are no choice to click.
    private const val MOST = 12

    /**
     * At most [MOST] of [things], in their order: those to be kept [first], and of dated ones, by their [textOf], the
     * nearest to [today], as a log of a year opens with those no one moves any more.
     */
    fun <T> of(
        things: List<T>,
        today: String?,
        first: List<T> = emptyList(),
        textOf: (T) -> String
    ): List<T> {
        if (things.size <= MOST) return things
        val day = today?.let { CalendarDate.ofIso(it) }

        val kept = things
            .sortedWith(compareBy({ it !in first }, { daysFrom(textOf(it), day) }))
            .take(MOST)
            .toSet()

        return things.filter { it in kept }
    }

    // How far the day [text] writes is from [day]; the farthest when either is missing.
    private fun daysFrom(text: String, day: CalendarDate?): Long {
        val written = CalendarDate.ISO_DAY_ALONE.find(text)?.let { CalendarDate.ofIso(it.value) }
        return if (day == null || written == null) Long.MAX_VALUE else abs(written.epochDay - day.epochDay)
    }
}
