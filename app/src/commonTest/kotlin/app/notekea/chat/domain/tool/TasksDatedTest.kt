package app.notekea.chat.domain.tool

import app.notekea.chat.domain.FakeActionRunner
import app.notekea.chat.domain.plan.FoundNotes
import app.notekea.chat.domain.plan.FoundRow
import app.notekea.chat.domain.tool.lookup.TasksTool
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * The third held-out batch, 2026-12-10: "tengo algo pendiente con fecha?" listed the open tasks and was answered
 * "none", the late ones read as done with. The tasks say how many are dated, and how many of those are late.
 */
class TasksDatedTest {
    @Test
    fun `the open tasks say how many are dated and how many of those are late`() = runTest {
        val runner = FakeActionRunner()
        val launch = RelativePath(value = "Projects/Launch.md")

        runner.found = FoundNotes(
            isTasks = true,
            rows = listOf(
                FoundRow(
                    note = launch,
                    cells = listOf("write the announcement"),
                    date = day(month = 10)
                ),
                FoundRow(note = launch, cells = listOf("book the flights"), date = day(month = 12)),
                FoundRow(note = launch, cells = listOf("record a demo"))
            )
        )

        val context = ToolContext(
            vaultPath = VAULT,
            notes = emptyList(),
            task = "tengo algo pendiente con fecha?",
            openNote = null,
            today = day(month = 11)
        )

        val said = TasksTool(actionRunner = runner)
            .run(
                call = ToolCall(name = TasksTool.NAME, arguments = emptyMap()),
                context = context
            )
            .forModel

        val counted = "2 of these 3 open tasks are dated, 1 of them late (still open)."
        assertTrue(actual = counted in said)
    }

    private fun day(month: Int) = CalendarDate(year = 2026, month = month, day = 20)
}
