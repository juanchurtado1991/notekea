package app.notekea.chat.domain.tool.app

import app.notekea.core.domain.time.CalendarDate
import kotlin.test.Test
import kotlin.test.assertEquals

class DatePhrasesTest {
    @Test
    fun `a count beyond any calendar is no day, and one within it still is`() {
        val today = CalendarDate(year = 2026, month = 12, day = 8)

        assertEquals(
            expected = listOf(
                null,
                null,
                CalendarDate(year = 2300, month = 12, day = 8),
                CalendarDate(year = 2026, month = 11, day = 8)
            ),
            actual = listOf(
                "in 99999999999 days",
                "99999999999 years ago",
                "in 274 years",
                "1 month ago"
            ).map { DatePhrases.of(phrase = it, today = today) }
        )
    }

    // Practice 10 (2026-12-15): in December, "before march 1" was due nine months ago.
    @Test
    fun `a day with no year is the nearest one, and a year written stands`() {
        val today = CalendarDate(year = 2026, month = 12, day = 15)

        assertEquals(
            expected = listOf("2027-03-01", "2026-11-15", "2026-12-24", "2026-03-01"),
            actual = listOf("march 1", "15 de noviembre", "december 24", "march 1, 2026").map {
                DatePhrases.of(phrase = it, today = today)?.iso
            }
        )
    }

    // Suite3 27 and its review (2026-12-13): a request names a time by its whole words, "player" no "ayer" and
    // "may I" no May; a year and "con fecha" do.
    @Test
    fun `a request names a day, a period or dates by its whole words`() {
        val named = listOf(
            "what is due next week?",
            "tareas de hoy",
            "tasks for the weekend",
            "what did I plan for Friday",
            "tareas de 2027",
            "tengo algo pendiente con fecha?",
            "what's overdue?",
            "anything on may 3?"
        )

        val unnamed = listOf(
            "q tareas tengo pendientes?",
            "pending tasks for the layer refactor",
            "May I see my pending tasks?",
            "any tasks in the Garden plan?"
        )

        assertEquals(
            expected = named.map { true } + unnamed.map { false },
            actual = (named + unnamed).map { DatePhrases.isTimeNamed(text = it) }
        )
    }
}
