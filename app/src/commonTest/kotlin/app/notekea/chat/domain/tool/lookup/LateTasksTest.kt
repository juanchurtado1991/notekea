package app.notekea.chat.domain.tool.lookup

import app.notekea.chat.domain.FakeActionRunner
import app.notekea.chat.domain.plan.FoundNotes
import app.notekea.chat.domain.plan.FoundRow
import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.ToolContext
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Suite3 29 (batches 13 to 16, 2026-12-12): "tengo algo pendiente con fecha?" was asked from today and kept none,
 * and the two late tasks were answered as none. From today is from now on, and a late task is still open.
 */
class LateTasksTest {
    private val runner = FakeActionRunner()
    private val today = CalendarDate(year = 2026, month = 12, day = 12)

    @Test
    fun `tasks from today keep the late ones, tasks from another day do not`() = runTest {
        runner.found = FoundNotes(
            isTasks = true,
            rows = listOf(
                row(text = "write the announcement", day = LATE),
                row(text = "renew the passport", day = NEXT)
            )
        )

        val fromToday = keptOf(from = "2026-12-12")
        val fromJanuary = keptOf(from = "2027-01-01")

        assertEquals(
            expected = listOf(2, 1),
            actual = listOf(fromToday, fromJanuary)
        )
    }

    // The tasks kept from [from] to the end of 2027, none listed when a "no open task" line leads.
    private suspend fun keptOf(from: String): Int {
        val context = ToolContext(
            vaultPath = VAULT,
            notes = emptyList(),
            task = "tengo algo pendiente con fecha?",
            openNote = null,
            today = today
        )

        val said = TasksTool(actionRunner = runner)
            .run(
                call = ToolCall(
                    name = TasksTool.NAME,
                    arguments = mapOf("from" to from, "to" to "2027-12-31")
                ),
                context = context
            ).forModel

        if (said.startsWith(prefix = "No open task")) return 0

        return said.lines().count { it.startsWith(prefix = "- ") }
    }

    private companion object {
        val LATE = CalendarDate(year = 2026, month = 10, day = 30)
        val NEXT = CalendarDate(year = 2027, month = 2, day = 3)
    }

    private fun row(text: String, day: CalendarDate) = FoundRow(
        note = RelativePath(value = "Projects/Launch.md"),
        cells = listOf(text),
        due = null,
        date = day
    )
}
