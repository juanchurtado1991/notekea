package app.notekea.core.domain.time

import app.notekea.core.domain.FakeClock
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class DescribeElapsedTimeUseCaseTest {
    private val now = Instant.fromEpochMilliseconds(NOW_MILLIS)
    private val describeElapsedTime = DescribeElapsedTimeUseCase(FakeClock(now))

    @Test
    fun `each range uses the largest whole unit`() {
        val cases = mapOf(
            30.seconds to ElapsedTime.JustNow,
            5.minutes to ElapsedTime.Minutes(5),
            59.minutes to ElapsedTime.Minutes(59),
            3.hours to ElapsedTime.Hours(3),
            1.days to ElapsedTime.Days(1),
            6.days to ElapsedTime.Days(6),
            7.days to ElapsedTime.Weeks(1),
            29.days to ElapsedTime.Weeks(4),
            30.days to ElapsedTime.Months(1),
            364.days to ElapsedTime.Months(12),
            365.days to ElapsedTime.Years(1),
            800.days to ElapsedTime.Years(2)
        )

        cases.forEach { (elapsed, expected) ->
            assertEquals(
                expected,
                describe(elapsed),
                elapsed.toString()
            )
        }
    }

    @Test
    fun `a time in the future counts as just now`() {
        assertEquals(
            ElapsedTime.JustNow,
            describe(-(2.hours))
        )
    }

    private fun describe(elapsed: Duration): ElapsedTime = describeElapsedTime(
        now - elapsed
    )

    companion object {
        private const val NOW_MILLIS = 1_800_000_000_000L
    }
}
