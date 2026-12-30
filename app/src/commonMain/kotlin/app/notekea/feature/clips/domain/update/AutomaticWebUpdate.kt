package app.notekea.feature.clips.domain.update

import app.notekea.core.common.time.CalendarDate
import app.notekea.core.common.time.LocalCalendar
import app.notekea.core.preferences.domain.AppPreferencesStore
import app.notekea.core.preferences.domain.WebUpdateLog
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow

class AutomaticWebUpdate(
    private val preferences: AppPreferencesStore,
    private val log: WebUpdateLog,
    private val clock: Clock,
    private val localCalendar: LocalCalendar,
    private val pause: Duration = 1.hours
) {
    fun turns(vaultPath: String): Flow<Unit> = flow {
        while (true) {
            val isDue = preferences.observe().first().webUpdate.isDue(
                CalendarDate.today(localCalendar, clock).epochDay,
                log.lastDay(vaultPath)
            )

            if (isDue) emit(Unit)
            delay(pause)
        }
    }

    suspend fun done(vaultPath: String) = log.mark(vaultPath, CalendarDate.today(localCalendar, clock).epochDay)

    suspend fun daysSinceLast(vaultPath: String): Int? = log
        .lastDay(vaultPath)
        ?.let { (CalendarDate.today(localCalendar, clock).epochDay - it).toInt().coerceAtLeast(0) }
}
