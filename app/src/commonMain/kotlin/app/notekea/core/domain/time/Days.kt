package app.notekea.core.domain.time

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlin.time.Clock

/** Today's date, then each new one at local midnight, for as long as it is collected. */
fun days(clock: Clock, localCalendar: LocalCalendar): Flow<CalendarDate> = flow {
    while (true) {
        val moment = localCalendar.momentOf(clock.now())
        emit(moment.date)
        delay(moment.untilNextMidnight)
    }
}.distinctUntilChanged()
