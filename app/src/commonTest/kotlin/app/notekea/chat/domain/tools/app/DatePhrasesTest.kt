package app.notekea.chat.domain.tools.app

import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.replyOf
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class DatePhrasesTest {
    @Test
    fun `a count beyond any calendar is no day, and one within it still is`() {
        val today = CalendarDate(2026, 12, 8)

        assertEquals(
            listOf(
                null,
                null,
                CalendarDate(2300, 12, 8),
                CalendarDate(2026, 11, 8)
            ),
            listOf(
                "in 99999999999 days",
                "99999999999 years ago",
                "in 274 years",
                "1 month ago"
            ).map { DatePhrases.of(it, today) }
        )
    }

    @Test
    fun `the date tool leads with this year's day and says the closer one of another year`() = runTest {
        val said = listOf("March 3", "December 28", "January 15, 2026").map { phrase ->
            replyOf(
                DateTool(),
                ToolContext(
                    VAULT,
                    emptyList(),
                    TurnTask("what did I do on $phrase"),
                    null,
                    CalendarDate(2026, 12, 22)
                ),
                "phrase" to phrase
            )
        }

        assertEquals(
            listOf(
                "date \"March 3\": 2026-03-03 (Tuesday). The next one is 2027-03-03 (Wednesday). " +
                    "Today is 2026-12-22 (Tuesday).",
                "date \"December 28\": 2026-12-28 (Monday). Today is 2026-12-22 (Tuesday).",
                "date \"January 15, 2026\": 2026-01-15 (Thursday). Today is 2026-12-22 (Tuesday)."
            ),
            said
        )
    }
}
