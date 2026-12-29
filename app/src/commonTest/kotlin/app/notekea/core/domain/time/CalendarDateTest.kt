package app.notekea.core.domain.time

import kotlin.test.Test
import kotlin.test.assertEquals

class CalendarDateTest {
    @Test
    fun `days count from 1970 both ways and come back to the same date`() {
        val dates = listOf(
            CalendarDate(1970, 1, 1),
            CalendarDate(1969, 12, 31),
            CalendarDate(2000, 2, 29),
            CalendarDate(2026, 10, 26),
            CalendarDate(1600, 3, 1)
        )

        assertEquals(
            listOf(0L, -1L, 11_016L, 20_752L, -135_080L) to dates,
            dates.map { it.epochDay } to
                dates.map { EPOCH.plusDays(it.epochDay) }
        )
    }

    @Test
    fun `moving by days crosses months, leap days and years`() {
        val start = CalendarDate(2024, 2, 28)

        assertEquals(
            listOf(
                CalendarDate(2024, 2, 29),
                CalendarDate(2024, 3, 1),
                CalendarDate(2023, 12, 31),
                CalendarDate(2025, 2, 28)
            ),
            listOf(1L, 2L, -59L, 366L).map { start.plusDays(it) }
        )
    }

    @Test
    fun `weekday, day of the year and ISO week, including weeks that belong to the next or previous year`() {
        assertEquals(
            listOf(
                Triple(1, 299, 2026 to 44),
                Triple(1, 365, 2025 to 1),
                Triple(5, 1, 2020 to 53),
                Triple(4, 1, 2026 to 1)
            ),
            listOf(
                CalendarDate(2026, 10, 26),
                CalendarDate(2024, 12, 30),
                CalendarDate(2021, 1, 1),
                CalendarDate(2026, 1, 1)
            ).map { Triple(it.dayOfWeek, it.dayOfYear, it.weekIn(WeekCount.ISO)) }
        )
    }

    @Test
    fun `a date is valid only when its month and day exist`() {
        assertEquals(
            listOf(true, false, true, false, false),
            listOf(
                CalendarDate(2024, 2, 29),
                CalendarDate(2026, 2, 29),
                CalendarDate(2000, 2, 29),
                CalendarDate(1900, 2, 29),
                CalendarDate(2026, 4, 31)
            ).map { it.isValid }
        )
    }

    @Test
    fun `moving by months keeps the day, or ends on the month's last when it has no such day`() {
        val endOfJanuary = CalendarDate(2024, 1, 31)

        assertEquals(
            listOf(
                CalendarDate(2024, 2, 29),
                CalendarDate(2025, 1, 31),
                CalendarDate(2023, 11, 30),
                CalendarDate(2025, 2, 28)
            ),
            listOf(1L, 12L, -2L, 13L).map { endOfJanuary.plusMonths(it) }
        )
    }

    @Test
    fun `a day that does not exist is counted on from its month's first day, never failing`() {
        val missing = CalendarDate(2026, 4, 31)
        val first = CalendarDate(2026, 5, 1)

        assertEquals(
            Triple(first.epochDay, first, 0),
            Triple(
                missing.epochDay,
                missing.plusDays(0),
                missing.compareTo(first)
            )
        )
    }

    // The code review of 2026-12-11: parts that were not numbers were dropped and a sign was read, so these were days.
    @Test
    fun `only three parts of digits joined by hyphens are a day`() {
        val days = listOf("2026-11-22", "2026-1-5")
        val texts = days + listOf("2026-11-22-", "2026--11-22", "+2026-1-5", "-5-1-1", "2026-11")

        assertEquals(
            listOf(
                CalendarDate(2026, 11, 22),
                CalendarDate(2026, 1, 5),
                null,
                null,
                null,
                null,
                null
            ),
            texts.map { CalendarDate.ofIso(it) }
        )
    }

    private companion object {
        val EPOCH = CalendarDate(1970, 1, 1)
    }
}
