package app.notekea.core.data

import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.domain.time.LocalMoment
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

/** The same instant is a different day and hour in each time zone, daylight saving time included. */
class JvmLocalCalendarTest {
    @Test
    fun `an instant near midnight UTC falls on the day of each time zone`() {
        val instant = Instant.parse("2026-10-26T23:30:00Z")

        assertEquals(
            listOf(
                LocalMoment(
                    CalendarDate(2026, 10, 26),
                    23,
                    30
                ),
                LocalMoment(
                    CalendarDate(2026, 10, 27),
                    8,
                    30
                ),
                LocalMoment(
                    CalendarDate(2026, 10, 26),
                    16,
                    30
                ),
                LocalMoment(
                    CalendarDate(2026, 10, 27),
                    0,
                    30
                )
            ),
            listOf(
                "UTC",
                "Asia/Tokyo",
                "America/Los_Angeles",
                "Europe/Madrid"
            ).map { zone ->
                JvmLocalCalendar(zone = { ZoneId.of(zone) }).momentOf(instant)
            }
        )
    }

    @Test
    fun `the zone is read at every call, so a change of the system's zone is seen at once`() {
        var zone = ZoneId.of("UTC")
        val calendar = JvmLocalCalendar({ zone })
        val instant = Instant.parse("2026-10-26T23:30:00Z")

        val before = calendar.momentOf(instant).date
        zone = ZoneId.of("Asia/Tokyo")

        assertEquals(
            listOf(26, 27).map { CalendarDate(2026, 10, it) },
            listOf(before, calendar.momentOf(instant).date)
        )
    }
}
