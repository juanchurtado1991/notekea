package app.notekea.core.domain.time

import kotlin.test.Test
import kotlin.test.assertEquals

/** The days a name no language reads may be: its numbers say, and the names that are known. */
class PossibleDaysTest {
    @Test
    fun `a name whose numbers are a day's may be it, whatever marks or script it is in, and no other text`() {
        val names = listOf(
            "2026-12-28",
            "2026.12.28",
            "2026 12 28",
            "٢٠٢٦-١٢-٢٨",
            "2026-12-28 Reunión con Ana",
            "Reunión 2026-12-28",
            "2026-13-28",
            "Shopping list"
        )

        val found = names.map { PossibleDays("YYYY-MM-DD").of(it) }

        assertEquals(List(4) { listOf(CHRISTMAS_WEEK) } + List(4) { emptyList() }, found)
    }

    @Test
    fun `a month nobody knows may be any with that day, and one that is known is only itself`() {
        val slavic = listOf(FakeCalendarLanguages.POLISH, FakeCalendarLanguages.CROATIAN)
        val days = PossibleDays("D MMMM YYYY", slavic + FakeCalendarLanguages.FRENCH)

        val months = listOf("31 كانون الأول 2026", "31 décembre 2026", "23 listopad 2026", "31 novembre 2026")
            .map { name -> days.of(name).map { it.month } }

        assertEquals(listOf(listOf(1, 3, 5, 7, 8, 10, 12), listOf(12), listOf(10, 11), emptyList()), months)
    }

    @Test
    fun `a weekday that is known leaves only the days it falls on`() {
        val days = PossibleDays("dddd D MMMM YYYY", listOf(FakeCalendarLanguages.FRENCH))

        assertEquals(
            listOf(listOf(9, 12), emptyList()),
            listOf("lundi 28 X 2026", "mardi 28 décembre 2026").map { name -> days.of(name).map { it.month } }
        )
    }

    @Test
    fun `a pattern without the year or the day says no day`() {
        val found = listOf("dddd D" to "Monday 28", "MMMM YYYY" to "December 2026", "DDD YYYY" to "362 2026")
            .map { (pattern, name) -> PossibleDays(pattern).of(name) }

        assertEquals(listOf(emptyList(), emptyList(), listOf(CHRISTMAS_WEEK)), found)
    }

    private companion object {
        val CHRISTMAS_WEEK = CalendarDate(2026, 12, 28)
    }
}
