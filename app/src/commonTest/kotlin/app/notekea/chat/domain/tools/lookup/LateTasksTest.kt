package app.notekea.chat.domain.tools.lookup

import app.notekea.chat.domain.FakeActionRunner
import app.notekea.chat.domain.actions.FoundNotes
import app.notekea.chat.domain.actions.FoundRow
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.understand.Asked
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

    // Batch 17 (2026-12-12): "q tareas tengo pendientes?" asked for today listed the two late tasks, and the
    // answer took them for all 18 open; the rows the range leaves out are counted. Suite3 29 (batch 17g): "dated
    // outside it or with no date" had the 12B at 4 bits look on for dated tasks when none was left; the two told apart.
    @Test
    fun `the open tasks a range leaves out are counted after those it keeps`() = runTest {
        runner.found = FoundNotes(
            isTasks = true,
            rows = listOf(
                row(text = "write the announcement", day = LATE),
                row(text = "renew the passport", day = NEXT),
                row(text = "water the plants", day = null)
            )
        )

        val said = saidOf(from = "2026-12-12", to = "2026-12-12")

        assertEquals(
            expected = true,
            actual = "(Left out: 1 open task with no date, 1 dated outside it." in said
        )
    }

    // Suite3 27 (batches 13 to 17o): "q tareas tengo pendientes?" was asked for today or a year, and the 16 tasks
    // with no date were left out of the answer. A request that names no day nor period lists every open task.
    @Test
    fun `a range is kept only when the request names a day or a period`() = runTest {
        runner.found = FoundNotes(
            isTasks = true,
            rows = listOf(
                row(text = "write the announcement", day = LATE),
                row(text = "call the printer", day = WEEK_AHEAD),
                row(text = "water the plants", day = null)
            )
        )

        val pending = saidOf(
            from = "2026-12-12",
            to = "2026-12-12",
            task = "q tareas tengo pendientes?",
            time = ""
        )

        val nextWeek = saidOf(
            from = "2026-12-14",
            to = "2026-12-20",
            task = "what is due next week?",
            time = "next week"
        )

        assertEquals(
            expected = listOf(true, false),
            actual = listOf(pending, nextWeek).map { said ->
                "water the plants" in said
            }
        )
    }

    // The tasks kept from [from] to the end of 2027, none listed when a "no open task" line leads.
    private suspend fun keptOf(from: String): Int {
        val said = saidOf(from = from, to = "2027-12-31")
        if (said.startsWith(prefix = "No open task")) return 0
        return said.lines().count { it.startsWith(prefix = "- ") }
    }

    private suspend fun saidOf(
        from: String,
        to: String,
        task: String = "tengo algo pendiente con fecha?",
        time: String = "con fecha"
    ): String {
        val context = ToolContext(
            vaultPath = VAULT,
            notes = emptyList(),
            task = task,
            openNote = null,
            today = today,
            reading = Asked(web = "", changes = emptySet(), time = time)
        )

        return TasksTool(actionRunner = runner)
            .run(
                call = ToolCall(
                    name = TasksTool.NAME,
                    arguments = mapOf("from" to from, "to" to to)
                ),
                context = context
            ).forModel
    }

    private fun row(text: String, day: CalendarDate?) = FoundRow(
        note = RelativePath(value = "Projects/Launch.md"),
        cells = listOf(text),
        due = null,
        date = day
    )

    private companion object {
        val LATE = CalendarDate(year = 2026, month = 10, day = 30)
        val NEXT = CalendarDate(year = 2027, month = 2, day = 3)
        val WEEK_AHEAD = CalendarDate(year = 2026, month = 12, day = 16)
    }
}
