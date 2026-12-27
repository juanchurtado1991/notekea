package app.notekea.chat.domain.frame

import app.notekea.core.domain.time.CalendarDate
import kotlin.math.abs

/** What is offered to choose from when more fits than the person can be shown. */
internal object FrameOffer {
    // More are no choice to click.
    private const val MOST = 12

    /**
     * At most [MOST] of [things], in their order: of dated ones, by their [textOf], the nearest to [today], as a log
     * of a year opens with those no one moves any more.
     */
    fun <T> of(things: List<T>, today: String?, textOf: (T) -> String): List<T> {
        val day = today?.let { CalendarDate.ofIso(it) }
        if (things.size <= MOST || day == null) return things.take(MOST)

        val kept = things
            .sortedBy { thing -> dayIn(textOf(thing))?.let { abs(it.epochDay - day.epochDay) } ?: Long.MAX_VALUE }
            .take(MOST)
            .toSet()

        return things.filter { it in kept }
    }

    private fun dayIn(text: String): CalendarDate? =
        CalendarDate.ISO_DAY_ALONE.find(text)?.let { CalendarDate.ofIso(it.value) }
}
