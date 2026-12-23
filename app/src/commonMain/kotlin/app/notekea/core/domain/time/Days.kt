package app.notekea.core.domain.time

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes

// A wait counts only the time the computer is awake, so the clock is read again often: after a sleep the day is right.
private val LONGEST_WAIT = 1.minutes

/** Today's date, then each new one at local midnight, for as long as it is collected. */
fun days(clock: Clock, localCalendar: LocalCalendar): Flow<CalendarDate> = flow {
    while (true) {
        val moment = localCalendar.momentOf(clock.now())
        emit(moment.date)
        delay(minOf(moment.untilNextMidnight, LONGEST_WAIT))
    }
}.distinctUntilChanged()
