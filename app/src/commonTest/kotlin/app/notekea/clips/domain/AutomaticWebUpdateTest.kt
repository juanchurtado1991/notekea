package app.notekea.clips.domain

import app.notekea.core.domain.time.FakeLocalCalendar
import app.notekea.core.preferences.domain.AppPreferences
import app.notekea.core.preferences.domain.FakeAppPreferencesStore
import app.notekea.core.preferences.domain.FakeWebUpdateLog
import app.notekea.core.preferences.domain.WebUpdateEvery
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/** When the web sources are updated on their own (the developer's request of 2026-11-13). */
@OptIn(ExperimentalCoroutinesApi::class)
class AutomaticWebUpdateTest {
    private var now = Instant.parse("2026-11-13T09:00:00Z")

    private val clock = object : Clock {
        override fun now(): Instant = now
    }

    private val calendar = FakeLocalCalendar()

    private val log = FakeWebUpdateLog()

    // Settings → General says when the web sources were last updated (2026-11-14).
    @Test
    fun `the last update is told in days ago, today being none, and never when there was none`() = runTest {
        val automatic = AutomaticWebUpdate(
            FakeAppPreferencesStore(AppPreferences()),
            log,
            clock,
            calendar
        )

        val never = automatic.daysSinceLast("/vault")
        automatic.done("/vault")
        val today = automatic.daysSinceLast("/vault")
        now = Instant.parse("2026-11-16T09:00:00Z")

        assertEquals(
            listOf(null, 0, 3),
            listOf(never, today, automatic.daysSinceLast("/vault"))
        )
    }

    @Test
    fun `never gives no turn, a turn that read nothing comes again, the next a week after one that did`() = runTest {
        val store = FakeAppPreferencesStore(AppPreferences())
        var turns = 0

        val automatic = AutomaticWebUpdate(
            store,
            log,
            clock,
            calendar,
            1.hours
        )

        val job = launch {
            // The update a turn asks for reads its pages from the second turn on: the first was offline.
            automatic.turns(vaultPath = "/vault").collect {
                turns++
                if (turns > 1) automatic.done("/vault")
            }
        }

        runCurrent()
        val never = turns

        store.save(AppPreferences(webUpdate = WebUpdateEvery.WEEKLY))
        advanceTimeBy(1.hours)
        runCurrent()
        val first = turns

        advanceTimeBy(1.hours)
        runCurrent()
        val retried = turns

        now += 6.days
        advanceTimeBy(1.hours)
        runCurrent()
        val beforeAWeek = turns

        now += 1.days
        advanceTimeBy(1.hours)
        runCurrent()
        job.cancel()

        assertEquals(
            listOf(0, 1, 2, 2, 3),
            listOf(never, first, retried, beforeAWeek, turns)
        )
    }

    // The code review of 2026-12-20: the days were counted in UTC, so an update at 22:00 in Bogotá was tomorrow's.
    @Test
    fun `the days since the last update are the person's own days`() = runTest {
        calendar.offsetHours = -5
        now = Instant.parse("2026-11-13T03:00:00Z")

        val automatic = AutomaticWebUpdate(
            FakeAppPreferencesStore(AppPreferences()),
            log,
            clock,
            calendar
        )

        automatic.done("/vault")
        now = Instant.parse("2026-11-13T06:00:00Z")

        assertEquals(
            1,
            automatic.daysSinceLast("/vault")
        )
    }

    @Test
    fun `an update is due when it never ran or its days have passed, and never when it is off`() {
        assertEquals(
            listOf(true, false, true, false),
            listOf(
                WebUpdateEvery.DAILY.isDue(100, null),
                WebUpdateEvery.WEEKLY.isDue(106, 100),
                WebUpdateEvery.WEEKLY.isDue(107, 100),
                WebUpdateEvery.NEVER.isDue(500, null)
            )
        )
    }
}
