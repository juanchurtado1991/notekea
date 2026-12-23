package app.notekea.chat.domain.tools.app

import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.replyOf
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DateToolTest {
    private suspend fun saidOf(code: String): String = replyOf(
        DateTool(),
        ToolContext(
            VAULT,
            emptyList(),
            TurnTask("what did I do that day?"),
            null,
            CalendarDate(2026, 12, 22)
        ),
        DateTool.DAY to code
    )

    @Test
    fun `the date tool leads with this year's day and says the closer one of another year`() = runTest {
        assertEquals(
            listOf(
                "date \"03-03\": 2026-03-03 (Tuesday). The next one is 2027-03-03 (Wednesday). " +
                    "Today is 2026-12-22 (Tuesday).",
                "date \"12-28\": 2026-12-28 (Monday). Today is 2026-12-22 (Tuesday).",
                "date \"2026-01-15\": 2026-01-15 (Thursday). Today is 2026-12-22 (Tuesday)."
            ),
            listOf("03-03", "12-28", "2026-01-15").map { saidOf(it) }
        )
    }

    @Test
    fun `a 29 February in a year with none is the next one there is`() = runTest {
        assertEquals(
            "date \"02-29\": 2028-02-29 (Tuesday). Today is 2026-12-22 (Tuesday).",
            saidOf("02-29")
        )
    }

    @Test
    fun `a month is told by its first and last day`() = runTest {
        assertEquals(
            "date \"+1month\": 2027-01-01 (Friday) to 2027-01-31 (Sunday). Today is 2026-12-22 (Tuesday).",
            saidOf("+1month")
        )
    }

    @Test
    fun `words that are no code are answered with the form to use`() = runTest {
        assertTrue(DayCode.HOW in saidOf("next Friday"))
    }
}
