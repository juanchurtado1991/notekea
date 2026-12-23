package app.notekea.core.domain.time

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class DaysTest {
    @Test
    fun `today is told at once, then each day as its local midnight comes`() = runTest {
        val start = Instant.parse("2026-11-05T22:00:00Z")

        val clock = object : Clock {
            override fun now(): Instant = start + currentTime.milliseconds
        }

        val told = days(clock, FakeLocalCalendar(offsetHours = 1)).take(3).toList()

        assertEquals(
            listOf(5, 6, 7).map { CalendarDate(2026, 11, it) } to 25.hours,
            told to currentTime.milliseconds
        )
    }

    @Test
    fun `a day that came while the computer slept is told within a minute of it waking`() = runTest {
        val start = Instant.parse("2026-11-05T12:00:00Z")
        var asleep = 0.hours

        val clock = object : Clock {
            override fun now(): Instant = start + asleep + currentTime.milliseconds
        }

        val told = mutableListOf<CalendarDate>()
        backgroundScope.launch { days(clock, FakeLocalCalendar(offsetHours = 1)).toList(told) }
        advanceTimeBy(1.hours)
        asleep = 20.hours
        advanceTimeBy(1.minutes)
        runCurrent()

        assertEquals(listOf(5, 6).map { CalendarDate(2026, 11, it) }, told)
    }
}
