package app.notekea.core.download.data

import app.notekea.core.domain.FakeClock
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

/** The speed shown next to a download: measured over a second or more, as browsers do. */
class DownloadSpeedMeterTest {
    private val clock = FakeClock(Instant.fromEpochMilliseconds(0))
    private val meter = DownloadSpeedMeter(clock)

    private fun after(millis: Int, doneBytes: Long): Long? {
        clock.currentTime += millis.milliseconds
        return meter.measure(doneBytes)
    }

    @Test
    fun `no speed before a second, then the bytes of the last second or more`() {
        val speeds = listOf(
            after(0, 0),
            after(400, 8_000_000),
            after(600, 20_000_000),
            after(500, 30_000_000),
            after(1_500, 50_000_000)
        )

        assertEquals(
            listOf(null, null, 20_000_000L, 20_000_000L, 15_000_000L),
            speeds
        )
    }

    @Test
    fun `a download that starts over measures again from there`() {
        after(0, 0)

        after(1_000, 10_000_000)

        val speeds = listOf(
            after(100, 0),
            after(2_000, 4_000_000)
        )

        assertEquals(
            listOf(10_000_000L, 2_000_000L),
            speeds
        )
    }
}
