package app.notekea.chat.domain.tool.change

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
 * The user suite of 2026-12-08: "add a task 'buy beans' to the recipe…" got a due date of today, a day nobody named.
 * A due date the task does not write and the date tool did not give is told once; called again, it is kept.
 */
class UnaskedDueTest {
    // The tasks proposed after each of two add_task with [due], for [task], the date tool asked [phrase] first.
    private suspend fun addedFor(task: String, due: String, phrase: String? = null): List<Int> {
        val context = ToolContext(
            vaultPath = VAULT,
            notes = listOf(entry(path = "Recipes/Black beans.md")),
            task = task,
            openNote = null,
            today = CalendarDate.ofIso(text = "2026-12-09")
        )

        phrase?.let {
            DateTool().run(
                call = ToolCall(
                    name = DateTool.NAME,
                    arguments = mapOf(DateTool.PHRASE to it)
                ),
                context = context
            )
        }

        val call = ToolCall(
            name = ChangeTools.addTask.name,
            arguments = mapOf("note" to "Recipes/Black beans", "text" to "Buy beans", "due" to due)
        )

        return List(size = 2) {
            ChangeTools.addTask.run(call = call, context = context)
            context.work.changes.size
        }
    }

    @Test
    fun `a due date nobody named is told once, one the task or the date tool gives is added at once`() =
        runTest {
            assertEquals(
                expected = listOf(listOf(0, 1), listOf(1, 2), listOf(1, 2)),
                actual = listOf(
                    addedFor(task = "add a task 'buy beans' to my black beans", due = "2026-12-09"),
                    addedFor(task = "add a task 'buy beans' due 2026-12-11", due = "2026-12-11"),
                    addedFor(
                        task = "add 'buy beans' for tomorrow",
                        due = "2026-12-10",
                        phrase = "tomorrow"
                    )
                )
            )
        }
}
