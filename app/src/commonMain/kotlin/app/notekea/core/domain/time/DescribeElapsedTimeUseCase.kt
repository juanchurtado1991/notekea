package app.notekea.core.domain.time

import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * Turns a past [Instant] into an [ElapsedTime] relative to the injected clock. Times in the future (a clock that
 * moved backwards) count as "just now" instead of producing negative values.
 */
class DescribeElapsedTimeUseCase(private val clock: Clock) {
    operator fun invoke(since: Instant): ElapsedTime {
        val elapsed = clock.now() - since

        return when {
            elapsed < 1.minutes -> ElapsedTime.JustNow
            elapsed < 1.hours -> ElapsedTime.Minutes(elapsed.inWholeMinutes.toInt())
            elapsed < 1.days -> ElapsedTime.Hours(elapsed.inWholeHours.toInt())
            elapsed < WEEK -> ElapsedTime.Days(elapsed.inWholeDays.toInt())
            elapsed < MONTH -> ElapsedTime.Weeks(elapsed.wholeUnits(WEEK))
            elapsed < YEAR -> ElapsedTime.Months(elapsed.wholeUnits(MONTH))
            else -> ElapsedTime.Years(elapsed.wholeUnits(YEAR))
        }
    }

    private fun Duration.wholeUnits(unit: Duration): Int = (this / unit).toInt()

    companion object {
        private const val DAYS_PER_MONTH = 30
        private const val DAYS_PER_WEEK = 7
        private const val DAYS_PER_YEAR = 365
        private val MONTH = DAYS_PER_MONTH.days
        private val WEEK = DAYS_PER_WEEK.days
        private val YEAR = DAYS_PER_YEAR.days
    }
}
