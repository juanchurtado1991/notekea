package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.loop.route.Asked
import app.notekea.chat.domain.loop.route.AskedChange
import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.ToolContext
import app.notekea.chat.domain.tool.words.SaidWords
import app.notekea.chat.domain.tool.words.WordsQuestions
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.tasks.NoteTask
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Changes that could not be done were answered "added" and failed at Do it, and a note used as a template made a copy
 * of it (the bug hunt of 2026-11-17, T3, T7, T12): they are refused before the card, saying why.
 */
class ImpossibleChangeTest {
    private val home = entry(
        path = "Home.md",
        metadata = NoteMetadata.NONE.copy(
            tasks = listOf("Call mom", "Call dentist", "Pay rent").map {
                NoteTask(stateIndex = 0, endIndex = 0, text = it, isDone = false)
            }
        )
    )

    private fun contextOf(
        task: String,
        lastNotes: List<String> = emptyList(),
        asked: Set<AskedChange> = emptySet(),
        template: String = ""
    ) = ToolContext(
        vaultPath = VAULT,
        notes = listOf(home) + OTHERS.map { entry(path = it) },
        task = task,
        openNote = null,
        lastNotes = lastNotes,
        // Every word of a task these tests give may name its place.
        reading = Asked(web = "", changes = asked, place = task),
        words = SaidWords(WordsQuestions.NEW_NOTE to listOf(template))
    )

    private suspend fun said(
        tool: ChangeTool,
        task: String,
        arguments: Map<String, String>,
        lastNotes: List<String> = emptyList(),
        asked: Set<AskedChange> = emptySet(),
        template: String = ""
    ): String = tool
        .run(
            call = ToolCall(name = tool.name, arguments = arguments),
            context = contextOf(task, lastNotes, asked, template)
        )
        .forModel
        .substringBefore(delimiter = ".")

    @Test
    fun `a note where one is, and a task no open task reads like, are refused before the card`() =
        runTest {
            assertEquals(
                expected = listOf(
                    "create_note: not added",
                    "complete_task: not added",
                    "complete_task: not added",
                    "complete_task: added"
                ),
                actual = listOf(
                    said(ChangeTools.createNote, "create a note Shopping list", SHOPPING),
                    said(ChangeTools.completeTask, "mark call as done", task(text = "call")),
                    said(ChangeTools.completeTask, "mark the gym as done", task(text = GYM)),
                    said(ChangeTools.completeTask, "mark pay rent as done", task(text = RENT))
                )
            )
        }

    @Test
    fun `a new note of the name of the last answer's note is refused, by the tool called`() =
        runTest {
            val made = mapOf("title" to "Shopping list", "folder" to "Lists")
            val written = made + mapOf("notes" to "Home", "text" to "Milk and eggs.")
            val template = mapOf("title" to "Meeting", "folder" to "Meetings")
            val last = listOf("Shopping list", "Templates/Meeting")

            assertEquals(
                expected = listOf(
                    "create_note: not added",
                    "write_note: not added",
                    "create_note: added",
                    "create_note: added"
                ),
                actual = listOf(
                    said(ChangeTools.createNote, "add milk to it", made, lastNotes = last),
                    said(ChangeTools.writeNote, "add milk to it", written, lastNotes = last),
                    said(ChangeTools.createNote, "a shopping list in Lists too", made),
                    said(ChangeTools.createNote, "a meeting note", template, lastNotes = last)
                )
            )

            val again = ChangeTools.writeNote.run(
                call = ToolCall(name = "write_note", arguments = written),
                context = contextOf(task = "add milk to it", lastNotes = last)
            )

            assertEquals(
                expected = true,
                actual = "call write_note with another title" in again.forModel
            )
        }

    @Test
    fun `a task no open task reads like is answered with the note's open tasks`() = runTest {
        val answer = ChangeTools
            .completeTask
            .run(
                call = ToolCall(name = "complete_task", arguments = task(text = "Go to the gym")),
                context = contextOf(task = "mark go to the gym as done")
            )
            .forModel

        assertEquals(
            expected = true,
            actual = "Its open tasks:\n- Call mom\n- Call dentist\n- Pay rent\n" in answer
        )
    }

    @Test
    fun `a note is a template only in a templates folder or where the task says template`() =
        runTest {
            assertEquals(
                expected = listOf(
                    "create_note: not added",
                    "create_note: added",
                    "create_note: added"
                ),
                actual = listOf(
                    said(
                        tool = ChangeTools.createNote,
                        task = "create a note Lista de compras like Shopping list",
                        arguments = mapOf(
                            "title" to "Lista de compras",
                            "template" to "Shopping list"
                        )
                    ),
                    said(
                        tool = ChangeTools.createNote,
                        task = "create a note Standup",
                        arguments = mapOf(
                            "title" to "Standup",
                            "template" to "Meeting"
                        )
                    ),
                    said(
                        tool = ChangeTools.createNote,
                        task = "create a note Groceries from the shopping list template",
                        template = "the shopping list template",
                        arguments = mapOf(
                            "title" to "Groceries",
                            "template" to "Shopping list"
                        )
                    )
                )
            )
        }

    // T12: the quoted task's own "set" read as another change, every time.
    @Test
    fun `a task is added whatever its words, and not where a tag is asked`() = runTest {
        assertEquals(
            expected = listOf("add_task: added", "add_task: added", "add_task: not added"),
            actual = listOf(
                said(
                    tool = ChangeTools.addTask,
                    task = "add \"set up the router\" to Home",
                    asked = setOf(AskedChange.ADD_TASK),
                    arguments = mapOf(
                        "note" to "Home",
                        "text" to "set up the router"
                    )
                ),
                said(
                    tool = ChangeTools.addTask,
                    task = "add move the couch to my Home note",
                    asked = setOf(AskedChange.ADD_TASK),
                    arguments = mapOf(
                        "note" to "Home",
                        "text" to "move the couch"
                    )
                ),
                said(
                    tool = ChangeTools.addTask,
                    task = "add the tag couch to Home",
                    asked = setOf(AskedChange.TAG),
                    arguments = mapOf(
                        "note" to "Home",
                        "text" to "tag couch"
                    )
                )
            )
        )
    }

    private fun task(text: String) = mapOf(
        "note" to "Home",
        "text" to text
    )

    private companion object {
        const val GYM = "Go to the gym"
        const val RENT = "**Pay rent**"
        val SHOPPING = mapOf("title" to "Shopping list")
        val OTHERS = listOf("Shopping list.md", "Templates/Meeting.md")
    }
}
