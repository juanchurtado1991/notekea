package app.notekea.core.domain.time

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** The next midnight where the user is, when Tasks and Suggestions list "today" again. */
class LocalMomentTest {
    @Test
    fun `the next midnight is counted on the user's clock, a whole day from midnight itself`() {
        val evening = Instant.parse("2026-12-20T22:30:15Z")
        val midnight = Instant.parse("2026-12-21T00:00:00Z")

        assertEquals(
            listOf(
                1.hours + 29.minutes + 45.seconds,
                3.hours + 29.minutes + 45.seconds,
                24.hours
            ),
            listOf(
                FakeLocalCalendar().momentOf(evening).untilNextMidnight,
                FakeLocalCalendar(offsetHours = -2).momentOf(evening).untilNextMidnight,
                FakeLocalCalendar().momentOf(midnight).untilNextMidnight
            )
        )
    }
}
