package app.notekea.core.domain.time

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** A moment as the user's clock on the wall shows it: a [date] and the [hour] (0 to 23), [minute] and [second]. */
data class LocalMoment(
    val date: CalendarDate,
    val hour: Int = 0,
    val minute: Int = 0,
    val second: Int = 0
) {
    /** How long until the next midnight on that clock: when "today" changes for a list that shows it. */
    val untilNextMidnight: Duration
        get() =
            (SECONDS_IN_DAY - hour * SECONDS_IN_HOUR - minute * SECONDS_IN_MINUTE - second).seconds

    private companion object {
        const val SECONDS_IN_MINUTE = 60
        const val SECONDS_IN_HOUR = 3_600
        const val SECONDS_IN_DAY = 86_400
    }
}
