package app.notekea.core.domain.time

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes

// A delay counts only awake time, so the clock is reread often to stay right after sleep.
private val LONGEST_WAIT = 1.minutes

fun days(clock: Clock, localCalendar: LocalCalendar): Flow<CalendarDate> = flow {
    while (true) {
        val moment = localCalendar.momentOf(clock.now())
        emit(moment.date)
        delay(minOf(moment.untilNextMidnight, LONGEST_WAIT))
    }
}.distinctUntilChanged()
