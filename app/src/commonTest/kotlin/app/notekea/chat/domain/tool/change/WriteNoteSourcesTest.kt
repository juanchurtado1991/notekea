package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.plan.ActionField
import app.notekea.chat.domain.plan.ActionKind
import app.notekea.chat.domain.plan.PlannedStep
import app.notekea.chat.domain.plan.VaultNames
import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.ToolContext
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A new note's notes are what it is written from, not what it changes: the loop's fifth run asked which garden note
 * for "a note Garden budget", and the review dropped every source of eight notes the 4B wrote, so none was written.
 */
class WriteNoteSourcesTest {
    private val context = ToolContext(
        vaultPath = VAULT,
        notes = listOf("Projects/Garden plan.md", "Projects/Budget 2026.md").map {
            entry(path = it)
        },
        task = "write a note Garden budget with what the garden was planned to cost and what has been spent",
        openNote = null
    )

    private val folders = ToolContext(
        vaultPath = VAULT,
        notes = listOf("Projects/Garden plan.md", "Archive/Old plan.md").map { entry(path = it) },
        task = "create an empty note called Index in Projects and another in Archive",
        openNote = null
    )

    @Test
    fun `a note written from two notes for the garden is added without asking which one`() =
        runTest {
            val result = ChangeTools.writeNote.run(
                call = ToolCall(
                    name = ChangeTools.writeNote.name,
                    arguments = mapOf(
                        "title" to "Garden budget",
                        "notes" to "Projects/Garden plan\nProjects/Budget 2026",
                        "text" to "The garden's planned cost and what was spent."
                    )
                ),
                context = context
            )

            assertEquals(
                expected = listOf(true, 1),
                actual = listOf(
                    result.forModel.startsWith(prefix = "write_note: added"),
                    context.work.changes.size
                )
            )
        }

    @Test
    fun `a new note written again under its title takes the earlier one's place`() = runTest {
        repeat(times = 2) { time ->
            ChangeTools.writeNote.run(
                call = ToolCall(
                    name = ChangeTools.writeNote.name,
                    arguments = mapOf(
                        "title" to "Garden budget",
                        "notes" to "Projects/Garden plan",
                        "text" to "The garden's planned cost, take ${time + 1}."
                    )
                ),
                context = context
            )
        }

        val texts = context.work.changes.map { step ->
            step[ActionField.TEXT]
        }

        assertEquals(expected = listOf("The garden's planned cost, take 2."), actual = texts)
    }

    // The code review of 2026-12-02: the second note took the first one's place, whatever its folder.
    @Test
    fun `new notes of one title in two folders are two notes`() = runTest {
        listOf("Projects", "Archive").forEach { folder ->
            ChangeTools.createNote.run(
                call = ToolCall(
                    name = ChangeTools.createNote.name,
                    arguments = mapOf(
                        "title" to "Index",
                        "folder" to folder
                    )
                ),
                context = folders
            )
        }

        val places = folders.work.changes.map { step ->
            step[ActionField.FOLDER]
        }

        assertEquals(
            expected = listOf("Projects", "Archive"),
            actual = places
        )
    }

    @Test
    fun `dropping notes keeps a new note's sources, and still drops the notes a change acts on`() {
        val work = context.work

        work.change(
            step = PlannedStep(
                kind = ActionKind.WRITE_FROM_NOTES,
                notes = listOf("Garden plan", "Budget 2026")
            )
        )

        work.change(
            step = PlannedStep(
                kind = ActionKind.ADD_TAG,
                notes = listOf("Garden plan", "Budget 2026")
            )
        )

        work.drop { it == "Budget 2026" }

        assertEquals(
            expected = listOf(listOf("Garden plan", "Budget 2026"), listOf("Garden plan")),
            actual = work.changes.map { it.notes }
        )
    }

    // The dictated diary note (dev exam Familia): the E2B names the note it creates as its source, and was told again
    // and again that no note has that name.
    @Test
    fun `a new note is not written from itself, nor from the open note then`() = runTest {
        val diary = ToolContext(
            vaultPath = VAULT,
            notes = listOf("Diario/2026-11-10.md", "Casa/Cumpleaños.md").map { entry(path = it) },
            task = "anota en el diario de hoy que Samuel ganó el partido de fútbol 3 a 1",
            openNote = RelativePath(value = "Casa/Cumpleaños.md")
        )

        val result = ChangeTools.writeNote.run(
            call = ToolCall(
                name = ChangeTools.writeNote.name,
                arguments = mapOf(
                    "title" to "2026-11-11",
                    "folder" to "Diario",
                    "notes" to "Diario/2026-11-11",
                    "text" to "Samuel ganó el partido de fútbol 3 a 1"
                )
            ),
            context = diary
        )

        val targets = VaultNames(notes = diary.notes, openNote = diary.openNote)
            .targetsOf(step = diary.work.changes.single())

        assertEquals(
            expected = listOf(true, emptyList<RelativePath>()),
            actual = listOf(
                result.forModel.startsWith(prefix = "write_note: added"),
                (targets as Outcome.Success).value.notes
            )
        )
    }

    // A person's report of 2026-12-04: in an empty vault, the E4B gave its new note the folder "Themes" and the
    // template "default", which the vault did not have and the request did not name, and asked where to put it.
    @Test
    fun `a folder and a template the request does not name are left out of a new note`() = runTest {
        val empty = ToolContext(
            vaultPath = VAULT,
            notes = emptyList(),
            task = "creame una nota a partir de esto:\nMartell\nTriptico",
            openNote = null
        )

        val result = ChangeTools.createNote.run(
            call = ToolCall(
                name = ChangeTools.createNote.name,
                arguments = mapOf(
                    "title" to "Martell",
                    "folder" to "Themes",
                    "template" to "default"
                )
            ),
            context = empty
        )

        assertEquals(
            expected = listOf<Any>(mapOf(ActionField.TITLE to "Martell"), true),
            actual = listOf(
                empty.work.changes.single().fields,
                "Left out, as the task does not name it: the folder \"Themes\" and the template \"default\"" in
                    result.forModel
            )
        )
    }

    // The same report, an untitled note open: the E4B made "Martell" empty, then wrote it, and the second failed.
    @Test
    fun `a note written after being made empty with the same title takes its place`() = runTest {
        val context = ToolContext(
            vaultPath = VAULT,
            notes = emptyList(),
            task = "crea una nota con:\nMartell\nTriptico",
            openNote = null
        )

        ChangeTools.createNote.run(
            call = ToolCall(
                name = ChangeTools.createNote.name,
                arguments = mapOf("title" to "Martell")
            ),
            context = context
        )

        ChangeTools.writeNote.run(
            call = ToolCall(
                name = ChangeTools.writeNote.name,
                arguments = mapOf("title" to "Martell", "text" to "The list: Triptico.")
            ),
            context = context
        )

        assertEquals(
            expected = listOf(ActionKind.WRITE_FROM_NOTES),
            actual = context.work.changes.map { it.kind }
        )
    }

    // The same report: the E4B made a note of each line of the text given, each holding all of it.
    @Test
    fun `the text a request gives goes into one new note, not one a line`() = runTest {
        val context = ToolContext(
            vaultPath = VAULT,
            notes = emptyList(),
            task = "crea una nota con:\nMartell\nTriptico",
            openNote = null
        )

        val results = listOf("Martell", "Triptico").map { title ->
            val result = ChangeTools.createNote.run(
                call = ToolCall(
                    name = ChangeTools.createNote.name,
                    arguments = mapOf("title" to title)
                ),
                context = context
            )

            result.forModel.substringBefore(delimiter = ".")
        }

        assertEquals(
            expected = listOf("create_note: added", "create_note: not added"),
            actual = results
        )
    }

    // The code review of the fix: the other way round, an empty note took the written one's place.
    @Test
    fun `a note made empty after one written with the same title is not added`() = runTest {
        val context = ToolContext(
            vaultPath = VAULT,
            notes = emptyList(),
            task = "write a note Martell about the brand",
            openNote = null
        )

        ChangeTools.writeNote.run(
            call = ToolCall(
                name = ChangeTools.writeNote.name,
                arguments = mapOf("title" to "Martell", "text" to "The brand.")
            ),
            context = context
        )

        ChangeTools.createNote.run(
            call = ToolCall(
                name = ChangeTools.createNote.name,
                arguments = mapOf("title" to "Martell")
            ),
            context = context
        )

        assertEquals(
            expected = listOf(ActionKind.WRITE_FROM_NOTES),
            actual = context.work.changes.map { it.kind }
        )
    }

    // The code review of the fix: a task's due date, "mañana" written as a date, was left out as a made-up place.
    @Test
    fun `a due date the task gives in words is kept, only a made-up folder or template is left out`() =
        runTest {
            val context = ToolContext(
                vaultPath = VAULT,
                notes = listOf(entry(path = "Home.md")),
                task = "añade la tarea pagar luz a Home para mañana",
                openNote = null
            )

            ChangeTools.addTask.run(
                call = ToolCall(
                    name = ChangeTools.addTask.name,
                    arguments = mapOf("note" to "Home", "text" to "pagar luz", "due" to "2026-12-06")
                ),
                context = context
            )

            assertEquals(
                expected = listOf("2026-12-06"),
                actual = context.work.changes.map { step ->
                    step[ActionField.DUE]
                }
            )
        }

    // The user suite of 2026-12-08: "add a task 'buy beans' to the recipe…" came due today, a day nobody named.
    @Test
    fun `a due date when the task names no day is left out, and said`() = runTest {
        val context = ToolContext(
            vaultPath = VAULT,
            notes = listOf(entry(path = "Recipes/Black beans.md")),
            task = "add a task 'buy beans' to the recipe that uses black beans",
            openNote = null
        )

        val said = ChangeTools
            .addTask
            .run(
                call = ToolCall(
                    name = ChangeTools.addTask.name,
                    arguments = mapOf(
                        "note" to "Recipes/Black beans",
                        "text" to "buy beans",
                        "due" to "2026-12-08"
                    )
                ),
                context = context
            )
            .forModel

        assertEquals(
            expected = listOf<Any?>(null, true),
            actual = listOf(
                context.work.changes.single()[ActionField.DUE],
                "Left out, as the task names no day: the due date \"2026-12-08\"." in said
            )
        )
    }
}
