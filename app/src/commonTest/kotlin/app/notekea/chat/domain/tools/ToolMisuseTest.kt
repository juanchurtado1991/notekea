package app.notekea.chat.domain.tools

import app.notekea.chat.domain.FakeActionRunner
import app.notekea.chat.domain.actions.FoundNotes
import app.notekea.chat.domain.actions.FoundRow
import app.notekea.chat.domain.model.SaidWords
import app.notekea.chat.domain.model.WordsQuestions
import app.notekea.chat.domain.tools.change.ChangeTools
import app.notekea.chat.domain.tools.lookup.TasksTool
import app.notekea.chat.domain.understand.Asked
import app.notekea.chat.domain.understand.AskedChange
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The fixes of "Why the loop fails" (`docs/agent-loop.md`, 2026-11-15): a change tool called for what another one
 * does is told once which to call, and the tasks tool gives each task's date and keeps those of a range.
 */
class ToolMisuseTest {
    private val runner = FakeActionRunner()

    private fun contextOf(
        task: String,
        asked: Set<AskedChange>,
        time: String,
        holds: String,
        place: String
    ) = ToolContext(
        VAULT,
        listOf(
            entry("Projects/Kitchen renovation.md"),
            entry("Meetings/2026-10-21 Kickoff.md")
        ),
        task,
        null,
        reading = Asked("", asked, time = time, place = place),
        words = SaidWords(WordsQuestions.NEW_NOTE to listOf("", holds))
    )

    private suspend fun said(
        tool: ChatTool,
        task: String,
        vararg arguments: Pair<String, String>,
        asked: Set<AskedChange> = emptySet(),
        time: String = "",
        holds: String = "",
        place: String = ""
    ): String {
        val context = contextOf(
            task,
            asked,
            time,
            holds,
            place
        )

        val call = ToolCall(
            tool.name,
            arguments.toMap()
        )

        return tool.run(call, context).forModel
    }

    @Test
    fun `a note the task says what to hold is pointed to write_note, an empty one is made`() = runTest {
        val filled = said(
            tool = ChangeTools.createNote,
            task = "write a note Authors listing every book with its author",
            "title" to "Authors",
            holds = "listing every book with its author"
        )

        val empty = said(
            tool = ChangeTools.createNote,
            task = "create a note Shopping",
            "title" to "Shopping"
        )

        assertTrue(filled.startsWith("create_note: not added. create_note makes an empty"))
        assertTrue(empty.startsWith("create_note: added."))
    }

    @Test
    fun `a task appended as text is pointed to add_task`() = runTest {
        val appended = said(
            tool = ChangeTools.append,
            task = "add a task 'buy basil seeds' to the kitchen renovation",
            "note" to "Projects/Kitchen renovation",
            "text" to "- [ ] buy basil seeds",
            asked = setOf(AskedChange.ADD_TASK)
        )

        assertTrue("add_task adds a task" in appended)
    }

    // Held-out 20 (2026-12-16): read as a task, the line was refused under its heading, then added loose at the end.
    @Test
    fun `a line put under the heading the task names is added, though it reads as a task`() = runTest {
        val appended = said(
            tool = ChangeTools.append,
            task = "agenda of the kickoff: go over the inspector panel",
            "note" to "Meetings/2026-10-21 Kickoff",
            "text" to "## Agenda\n\n- go over the inspector panel",
            asked = setOf(AskedChange.ADD_TASK),
            place = "agenda"
        )

        assertTrue(appended.startsWith("append: added."))
    }

    @Test
    fun `complete_task where a status is set or a task added is pointed to the tool for it`() = runTest {
        val status = said(
            tool = ChangeTools.completeTask,
            task = "pon status done en el proyecto que vence el 15 de noviembre",
            "note" to "Projects/Kitchen renovation",
            "text" to "finish",
            asked = setOf(AskedChange.PROPERTY)
        )

        val added = said(
            tool = ChangeTools.completeTask,
            task = "the kickoff meeting has an open task for Ana; add 'review the announcement'",
            "note" to "Meetings/2026-10-21 Kickoff",
            "text" to "review the announcement",
            asked = setOf(AskedChange.ADD_TASK)
        )

        assertTrue("set_property sets a property" in status)
        assertTrue("add_task adds a task" in added)
    }

    @Test
    fun `the tasks tool gives each task's date and keeps only those of the range asked`() = runTest {
        runner.found = FoundNotes(
            isTasks = true,
            rows = listOf(
                row(
                    "book the moving truck",
                    CalendarDate(2027, 1, 15)
                ),
                row(
                    "renew the passport",
                    CalendarDate(2027, 2, 3)
                ),
                row("call the plumber", null)
            )
        )

        val tasks = TasksTool(runner)

        val january = said(
            tasks,
            "my open tasks due in January 2027",
            "from" to "2027-01-01",
            "to" to "2027-01-31",
            time = "in January 2027"
        )

        val all = said(tasks, "my open tasks")

        assertEquals(
            "show_tasks :\n- \"Projects/Move\" book the moving truck (later, due 2027-01-15 (Friday))" +
                "\n(Left out: 1 open task with no date, 1 dated outside it. Tasks with no from or to " +
                "lists every one.)",
            january
        )

        assertEquals(
            3,
            all.lines().count { it.startsWith("- ") }
        )
    }

    private fun row(text: String, date: CalendarDate?) = FoundRow(
        RelativePath("Projects/Move.md"),
        listOf(text),
        due = "later",
        date = date
    )
}
