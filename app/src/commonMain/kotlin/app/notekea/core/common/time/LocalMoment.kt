package app.notekea.core.common.time

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

data class LocalMoment(
    val date: CalendarDate,
    val hour: Int = 0,
    val minute: Int = 0,
    val second: Int = 0
) {
    val untilNextMidnight: Duration
        get() = (SECONDS_IN_DAY - hour * SECONDS_IN_HOUR - minute * SECONDS_IN_MINUTE - second).seconds

    private companion object {
        const val SECONDS_IN_MINUTE = 60
        const val SECONDS_IN_HOUR = 3_600
        const val SECONDS_IN_DAY = 86_400
    }
}
