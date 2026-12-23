package app.notekea.chat.domain.tools.app

import app.notekea.core.domain.time.CalendarDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The days, months and periods a code names, counted by the app. */
class DayCodeTest {
    // A Tuesday.
    private val today = CalendarDate(2026, 11, 17)

    private fun readOf(vararg codes: String): List<String?> = codes.map { DayCode.of(it, today)?.iso }

    @Test
    fun `days are counted from today, and from a day the code names`() {
        assertEquals(
            listOf("2026-11-17", "2026-11-18", "2026-11-03", "2026-12-17", "2027-11-17", "2026-03-27", "2026-11-27"),
            readOf("today", "+1d", "-2w", "+1m", "+1y", "2026-04-03-1w", "fri+1w")
        )
    }

    @Test
    fun `a month on from the 31st is the month's last day`() {
        assertEquals("2026-02-28", DayCode.of("+1m", CalendarDate(2026, 1, 31))?.iso)
    }

    @Test
    fun `a weekday is the coming one, next week's or the last one, never today`() {
        assertEquals(
            listOf("2026-11-20", "2026-11-27", "2026-11-13", "2026-11-24", "2026-11-24", "2026-11-10"),
            readOf("fri", "+1fri", "-1fri", "tue", "+1tue", "-1tue")
        )
    }

    @Test
    fun `a month or a period is from its first day to its last`() {
        assertEquals(
            listOf(
                "2026-12-01 – 2026-12-31",
                "2027-02-01 – 2027-02-28",
                "2026-11-16 – 2026-11-22",
                "2026-11-23 – 2026-11-29",
                "2026-10-01 – 2026-10-31",
                "2026-01-01 – 2026-12-31"
            ),
            readOf("--12", "2027-02", "week", "+1week", "-1month", "year")
        )
    }

    @Test
    fun `words, and days the calendar has not, are no code's`() {
        assertEquals(
            List(9) { null },
            readOf("tomorrow", "mañana", "", "someday", "02-31", "2026-13", "--13", "2026-02-30", "+99999d")
        )
    }

    @Test
    fun `without today only a code with its year is read`() {
        assertEquals(
            listOf("2027-02-03", "2027-02-01 – 2027-02-28", null, null, null),
            listOf("2027-02-03", "2027-02", "today", "02-03", "week").map { DayCode.of(it, null)?.iso }
        )
    }

    // "mar" is March, and Tuesday in Spanish, French and Italian: "el martes" was due on 31 March.
    @Test
    fun `no month is said by a name, which another language may give a weekday`() {
        val names = listOf("mar", "may", "dec")

        assertEquals(
            listOf<Any?>(emptyList<String>(), "2026-11-24"),
            listOf(names.filter { DayCode.isCode(it) }, DayCode.of("tue", today)?.iso)
        )
    }

    // llama.cpp turns a pattern into a grammar only when it is anchored and without escapes.
    @Test
    fun `the schema's pattern admits every code and an empty one only where a day is optional`() {
        val patterns = listOf(DayCode.SCHEMA, DayCode.OPTIONAL_SCHEMA)
            .map { it.substringAfter("\"pattern\":\"").removeSuffix("\"}") }

        val codes = listOf("2026-03-05", "03-05", "--03", "+1fri", "-1month", "today+2w", DayCode.LONGEST)

        assertTrue(patterns.all { it.startsWith("^(") && it.endsWith("$") && '\\' !in it && "(?" !in it })

        assertEquals(
            listOf(codes, codes + ""),
            patterns.map { pattern -> (codes + "" + "friday").filter { Regex(pattern).matches(it) } }
        )
    }
}
