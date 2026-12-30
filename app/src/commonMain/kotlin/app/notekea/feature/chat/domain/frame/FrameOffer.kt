package app.notekea.feature.chat.domain.frame

import app.notekea.core.common.time.CalendarDate
import kotlin.math.abs

internal object FrameOffer {
    private const val MOST = 12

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

    private fun daysFrom(text: String, day: CalendarDate?): Long {
        val written = CalendarDate.ISO_DAY_ALONE.find(text)?.let { CalendarDate.ofIso(it.value) }
        return if (day == null || written == null) Long.MAX_VALUE else abs(written.epochDay - day.epochDay)
    }
}
