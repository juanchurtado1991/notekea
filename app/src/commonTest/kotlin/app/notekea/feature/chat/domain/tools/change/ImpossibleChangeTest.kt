package app.notekea.feature.chat.domain.tools.change

import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.core.notes.domain.tasks.NoteTask
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.frame.FrameCount
import app.notekea.feature.chat.domain.frame.FrameTarget
import app.notekea.feature.chat.domain.frame.TaskFrame
import app.notekea.feature.chat.domain.frame.entriesOf
import app.notekea.feature.chat.domain.model.SaidWords
import app.notekea.feature.chat.domain.model.WordsQuestions
import app.notekea.feature.chat.domain.tools.ToolCall
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.tools.replyOf
import app.notekea.feature.chat.domain.turn.TurnTask
import app.notekea.feature.chat.domain.understand.Asked
import app.notekea.feature.chat.domain.understand.AskedChange
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class ImpossibleChangeTest {
    private val home = entry(
        "Home.md",
        metadata = NoteMetadata.NONE.copy(
            tasks = listOf("Call mom", "Call dentist", "Pay rent").map {
                NoteTask(0, 0, it, false)
            }
        )
    )

    private fun contextOf(
        task: String,
        lastNotes: List<String> = emptyList(),
        asked: Set<AskedChange> = emptySet(),
        template: String = "",
        frame: TaskFrame? = null
    ) = ToolContext(
        VAULT,
        listOf(home) + OTHERS.map { entry(it) },
        TurnTask(task),
        null,
        lastNotes = lastNotes,
        frame = frame,
        reading = Asked("", asked, place = task),
        words = SaidWords(WordsQuestions.NEW_NOTE to listOf(template))
    )

    private suspend fun said(
        tool: ChangeTool,
        task: String,
        arguments: Map<String, String>,
        lastNotes: List<String> = emptyList(),
        asked: Set<AskedChange> = emptySet(),
        template: String = ""
    ): String = replyOf(tool, contextOf(task, lastNotes, asked, template), arguments).substringBefore(".")

    @Test
    fun `a note where one is, and a task no open task reads like, are refused before the card`() = runTest {
        assertEquals(
            listOf(
                "create_note: not added",
                "complete_task: not added",
                "complete_task: not added",
                "complete_task: not added",
                "complete_task: added"
            ),
            listOf(
                said(ChangeTools.createNote, "create a note Shopping list", SHOPPING),
                said(ChangeTools.completeTask, "mark call as done", task("call")),
                said(ChangeTools.completeTask, "mark the gym as done", task(GYM)),
                said(ChangeTools.completeTask, "mark pay rent and utilities as done", task("pay rent and utilities")),
                said(ChangeTools.completeTask, "mark pay rent as done", task(RENT))
            )
        )
    }

    @Test
    fun `the task the person chose is the one ticked, a call of another told so until it is`() = runTest {
        val store = FakeNoteContentStore()
        store.texts[home.file.path] = "- [ ] Call mom\n- [ ] Call dentist\n- [ ] Pay rent\n"
        val tool = CompleteTaskTool(NoteTextCache(store))
        val chosen = FrameTarget(home.file.path, entriesOf("- [ ] Call mom"))

        val frame = TaskFrame(listOf(chosen), FrameCount.ONE, listOf(home.file.path))
        val context = contextOf("mark call as done", frame = frame)

        val other = replyOf(tool, context, task("Call dentist"))
        replyOf(tool, context, task("Call my mom"))
        replyOf(tool, context, task("Pay rent"))

        assertEquals(
            listOf(true, listOf("Call mom", "Pay rent")),
            listOf(
                "means \"- [ ] Call mom\", not \"- [ ] Call dentist\"" in other,
                context.work.changes.map { it[ActionField.TEXT] }
            )
        )
    }

    @Test
    fun `a task written under two headings is asked about, and both are ticked when the task means every one`() =
        runTest {
            val store = FakeNoteContentStore()
            store.texts[home.file.path] = "# Lunes\n- [ ] Pay rent\n# Viernes\n- [ ] Pay rent\n"
            val tool = CompleteTaskTool(NoteTextCache(store))
            val every = TaskFrame(listOf(FrameTarget(home.file.path)), FrameCount.EVERY, listOf(home.file.path))
            val (one, all) = listOf(null, every).map { contextOf("mark pay rent as done", frame = it) }

            val told = replyOf(tool, one, task("Pay rent"))
            repeat(2) { replyOf(tool, all, task("Pay rent")) }

            assertEquals(
                listOf(true, 0, listOf("Lunes", "Viernes")),
                listOf(
                    "- [ ] Pay rent (Lunes)\n- [ ] Pay rent (Viernes)" in told,
                    one.work.changes.size,
                    all.work.changes.map { it.section }
                )
            )
        }

    @Test
    fun `a new note of the name of the last answer's note is refused, by the tool called`() = runTest {
        val made = mapOf("title" to "Shopping list", "folder" to "Lists")
        val written = made + mapOf("notes" to "Home", "text" to "Milk and eggs.")
        val template = mapOf("title" to "Meeting", "folder" to "Meetings")
        val last = listOf("Shopping list", "Templates/Meeting")

        assertEquals(
            listOf(
                "create_note: not added",
                "write_note: not added",
                "create_note: added",
                "create_note: added"
            ),
            listOf(
                said(ChangeTools.createNote, "add milk to it", made, last),
                said(ChangeTools.writeNote, "add milk to it", written, last),
                said(ChangeTools.createNote, "a shopping list in Lists too", made),
                said(ChangeTools.createNote, "a meeting note", template, last)
            )
        )

        val again = ChangeTools.writeNote.run(ToolCall("write_note", written), contextOf("add milk to it", last))

        assertEquals(true, "call write_note with another title" in again.forModel)
    }

    @Test
    fun `a task no open task reads like is answered with the note's open tasks`() = runTest {
        val answer = replyOf(ChangeTools.completeTask, contextOf("mark go to the gym as done"), task("Go to the gym"))

        assertEquals(true, "Its open tasks:\n- Call mom\n- Call dentist\n- Pay rent\n" in answer)
    }

    @Test
    fun `a note is a template only in a templates folder or where the task says template`() = runTest {
        assertEquals(
            listOf(
                "create_note: not added",
                "create_note: added",
                "create_note: added"
            ),
            listOf(
                said(
                    ChangeTools.createNote,
                    "create a note Lista de compras like Shopping list",
                    mapOf("title" to "Lista de compras", "template" to "Shopping list")
                ),
                said(
                    ChangeTools.createNote,
                    "create a note Standup",
                    mapOf("title" to "Standup", "template" to "Meeting")
                ),
                said(
                    ChangeTools.createNote,
                    "create a note Groceries from the shopping list template",
                    template = "the shopping list template",
                    arguments = mapOf("title" to "Groceries", "template" to "Shopping list")
                )
            )
        )
    }

    @Test
    fun `a task is added whatever its words, and not where a tag is asked`() = runTest {
        assertEquals(
            listOf("add_task: added", "add_task: added", "add_task: not added"),
            listOf(
                said(
                    ChangeTools.addTask,
                    "add \"set up the router\" to Home",
                    asked = setOf(AskedChange.ADD_TASK),
                    arguments = mapOf("note" to "Home", "text" to "set up the router")
                ),
                said(
                    ChangeTools.addTask,
                    "add move the couch to my Home note",
                    asked = setOf(AskedChange.ADD_TASK),
                    arguments = mapOf("note" to "Home", "text" to "move the couch")
                ),
                said(
                    ChangeTools.addTask,
                    "add the tag couch to Home",
                    asked = setOf(AskedChange.TAG),
                    arguments = mapOf("note" to "Home", "text" to "tag couch")
                )
            )
        )
    }

    private fun task(text: String) = mapOf("note" to "Home", "text" to text)

    private companion object {
        const val GYM = "Go to the gym"
        const val RENT = "**Pay rent**"
        val SHOPPING = mapOf("title" to "Shopping list")
        val OTHERS = listOf("Shopping list.md", "Templates/Meeting.md")
    }
}
