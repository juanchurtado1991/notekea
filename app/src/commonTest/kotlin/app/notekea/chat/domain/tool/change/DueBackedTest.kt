package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.plan.ActionField
import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.ToolContext
import app.notekea.chat.domain.tool.app.DateTool
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The user suite of 2026-12-08: "add a task 'buy beans' to the recipe" came due today, a day nobody named. A due date
 * is the date tool's for the task's words, or written in the task.
 */
class DueBackedTest {
    private fun contextOf(task: String) = ToolContext(
        vaultPath = VAULT,
        notes = listOf(entry(path = "Recipes/Black beans.md")),
        task = task,
        openNote = null,
        today = CalendarDate(year = 2026, month = 12, day = 8)
    )

    private suspend fun added(context: ToolContext, due: String): String? {
        ChangeTools.addTask.run(
            call = ToolCall(
                name = ChangeTools.addTask.name,
                arguments = mapOf(
                    "note" to "Recipes/Black beans",
                    "text" to "buy beans",
                    "due" to due
                )
            ),
            context = context
        )

        return context.work.changes.single()[ActionField.DUE]
    }

    @Test
    fun `a due date the task names no day for is left out, one the date tool gave is kept`() =
        runTest {
            val undated =
                contextOf(task = "add a task 'buy beans' to the recipe that uses black beans")

            val dated =
                contextOf(task = "add a task 'buy beans' to the black beans recipe for tomorrow")

            DateTool().run(
                call = ToolCall(
                    name = DateTool.NAME,
                    arguments = mapOf("phrase" to "tomorrow")
                ),
                context = dated
            )

            assertEquals(
                expected = listOf(null, "2026-12-09"),
                actual = listOf(
                    added(context = undated, due = "2026-12-08"),
                    added(context = dated, due = "2026-12-09")
                )
            )
        }

    // A day the task writes in words is kept without the date tool: "para mañana" is the 9th, worked out by the app.
    @Test
    fun `a due date the task names in words is kept without the date tool`() = runTest {
        val context =
            contextOf(task = "añade la tarea comprar frijoles a la receta de frijoles para mañana")

        assertEquals(
            expected = "2026-12-09",
            actual = added(context = context, due = "2026-12-09")
        )
    }
}
