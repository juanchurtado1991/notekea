package app.notekea.clips.domain

import app.notekea.core.domain.time.FakeLocalCalendar
import app.notekea.core.preferences.domain.AppPreferences
import app.notekea.core.preferences.domain.FakeAppPreferencesStore
import app.notekea.core.preferences.domain.WebUpdateEvery
import app.notekea.core.preferences.domain.WebUpdateLog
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
    private var now = Instant.parse(input = "2026-11-13T09:00:00Z")

    private val clock = object : Clock {
        override fun now(): Instant = now
    }

    private val calendar = FakeLocalCalendar()

    private val log = object : WebUpdateLog {
        val days = mutableMapOf<String, Long>()

        override suspend fun lastDay(vaultPath: String): Long? = days[vaultPath]

        override suspend fun mark(vaultPath: String, day: Long) {
            days[vaultPath] = day
        }
    }

    // Settings → General says when the web sources were last updated (2026-11-14).
    @Test
    fun `the last update is told in days ago, today being none, and never when there was none`() =
        runTest {
            val automatic = AutomaticWebUpdate(
                preferences = FakeAppPreferencesStore(initial = AppPreferences()),
                log = log,
                clock = clock,
                localCalendar = calendar
            )

            val never = automatic.daysSinceLast(vaultPath = "/vault")
            automatic.done(vaultPath = "/vault")
            val today = automatic.daysSinceLast(vaultPath = "/vault")
            now = Instant.parse(input = "2026-11-16T09:00:00Z")

            assertEquals(
                expected = listOf(null, 0, 3),
                actual = listOf(never, today, automatic.daysSinceLast(vaultPath = "/vault"))
            )
        }

    @Test
    fun `never gives no turn, a turn that read nothing comes again, the next a week after one that did`() =
        runTest {
            val store = FakeAppPreferencesStore(initial = AppPreferences())
            var turns = 0

            val automatic = AutomaticWebUpdate(
                preferences = store,
                log = log,
                clock = clock,
                localCalendar = calendar,
                pause = 1.hours
            )

            val job = launch {
                // The update a turn asks for reads its pages from the second turn on: the first was offline.
                automatic.turns(vaultPath = "/vault").collect {
                    turns++
                    if (turns > 1) automatic.done(vaultPath = "/vault")
                }
            }

            runCurrent()
            val never = turns

            store.save(preferences = AppPreferences(webUpdate = WebUpdateEvery.WEEKLY))
            advanceTimeBy(delayTime = 1.hours)
            runCurrent()
            val first = turns

            advanceTimeBy(delayTime = 1.hours)
            runCurrent()
            val retried = turns

            now += 6.days
            advanceTimeBy(delayTime = 1.hours)
            runCurrent()
            val beforeAWeek = turns

            now += 1.days
            advanceTimeBy(delayTime = 1.hours)
            runCurrent()
            job.cancel()

            assertEquals(
                expected = listOf(0, 1, 2, 2, 3),
                actual = listOf(never, first, retried, beforeAWeek, turns)
            )
        }

    // The code review of 2026-12-20: the days were counted in UTC, so an update at 22:00 in Bogotá was tomorrow's.
    @Test
    fun `the days since the last update are the person's own days`() = runTest {
        calendar.offsetHours = -5
        now = Instant.parse(input = "2026-11-13T03:00:00Z")

        val automatic = AutomaticWebUpdate(
            preferences = FakeAppPreferencesStore(initial = AppPreferences()),
            log = log,
            clock = clock,
            localCalendar = calendar
        )

        automatic.done(vaultPath = "/vault")
        now = Instant.parse(input = "2026-11-13T06:00:00Z")

        assertEquals(
            expected = 1,
            actual = automatic.daysSinceLast(vaultPath = "/vault")
        )
    }

    @Test
    fun `an update is due when it never ran or its days have passed, and never when it is off`() {
        assertEquals(
            expected = listOf(true, false, true, false),
            actual = listOf(
                WebUpdateEvery.DAILY.isDue(today = 100, lastDay = null),
                WebUpdateEvery.WEEKLY.isDue(today = 106, lastDay = 100),
                WebUpdateEvery.WEEKLY.isDue(today = 107, lastDay = 100),
                WebUpdateEvery.NEVER.isDue(today = 500, lastDay = null)
            )
        )
    }
}
