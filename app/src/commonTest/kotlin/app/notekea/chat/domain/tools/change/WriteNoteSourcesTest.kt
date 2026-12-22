package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.actions.VaultNames
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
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
        VAULT,
        listOf("Projects/Garden plan.md", "Projects/Budget 2026.md").map {
            entry(it)
        },
        "write a note Garden budget with what the garden was planned to cost and what has been spent",
        null
    )

    private val folders = ToolContext(
        VAULT,
        listOf("Projects/Garden plan.md", "Archive/Old plan.md").map { entry(it) },
        "create an empty note called Index in Projects and another in Archive",
        null
    )

    @Test
    fun `a note written from two notes for the garden is added without asking which one`() = runTest {
        val result = ChangeTools.writeNote.run(
            ToolCall(
                ChangeTools.writeNote.name,
                mapOf(
                    "title" to "Garden budget",
                    "notes" to "Projects/Garden plan\nProjects/Budget 2026",
                    "text" to "The garden's planned cost and what was spent."
                )
            ),
            context
        )

        assertEquals(
            listOf(true, 1),
            listOf(
                result.forModel.startsWith("write_note: added"),
                context.work.changes.size
            )
        )
    }

    @Test
    fun `a new note written again under its title takes the earlier one's place`() = runTest {
        repeat(2) { time ->
            ChangeTools.writeNote.run(
                ToolCall(
                    ChangeTools.writeNote.name,
                    mapOf(
                        "title" to "Garden budget",
                        "notes" to "Projects/Garden plan",
                        "text" to "The garden's planned cost, take ${time + 1}."
                    )
                ),
                context
            )
        }

        val texts = context.work.changes.map { step ->
            step[ActionField.TEXT]
        }

        assertEquals(listOf("The garden's planned cost, take 2."), texts)
    }

    // The code review of 2026-12-02: the second note took the first one's place, whatever its folder.
    @Test
    fun `new notes of one title in two folders are two notes`() = runTest {
        listOf("Projects", "Archive").forEach { folder ->
            ChangeTools.createNote.run(
                ToolCall(
                    ChangeTools.createNote.name,
                    mapOf(
                        "title" to "Index",
                        "folder" to folder
                    )
                ),
                folders
            )
        }

        val places = folders.work.changes.map { step ->
            step[ActionField.FOLDER]
        }

        assertEquals(
            listOf("Projects", "Archive"),
            places
        )
    }

    @Test
    fun `dropping notes keeps a new note's sources, and still drops the notes a change acts on`() {
        val work = context.work

        work.change(
            PlannedStep(
                ActionKind.WRITE_FROM_NOTES,
                notes = listOf("Garden plan", "Budget 2026")
            )
        )

        work.change(
            PlannedStep(
                ActionKind.ADD_TAG,
                notes = listOf("Garden plan", "Budget 2026")
            )
        )

        work.drop { it == "Budget 2026" }

        assertEquals(
            listOf(listOf("Garden plan", "Budget 2026"), listOf("Garden plan")),
            work.changes.map { it.notes }
        )
    }

    // The dictated diary note (dev exam Familia): the E2B names the note it creates as its source, and was told again
    // and again that no note has that name.
    @Test
    fun `a new note is not written from itself, nor from the open note then`() = runTest {
        val diary = ToolContext(
            VAULT,
            listOf("Diario/2026-11-10.md", "Casa/Cumpleaños.md").map { entry(it) },
            "anota en el diario de hoy que Samuel ganó el partido de fútbol 3 a 1",
            RelativePath("Casa/Cumpleaños.md")
        )

        val result = ChangeTools.writeNote.run(
            ToolCall(
                ChangeTools.writeNote.name,
                mapOf(
                    "title" to "2026-11-11",
                    "folder" to "Diario",
                    "notes" to "Diario/2026-11-11",
                    "text" to "Samuel ganó el partido de fútbol 3 a 1"
                )
            ),
            diary
        )

        val targets = VaultNames(notes = diary.notes, openNote = diary.openNote)
            .targetsOf(diary.work.changes.single())

        assertEquals(
            listOf(true, emptyList<RelativePath>()),
            listOf(
                result.forModel.startsWith("write_note: added"),
                (targets as Outcome.Success).value.notes
            )
        )
    }

    // A person's report of 2026-12-04: in an empty vault, the E4B gave its new note the folder "Themes" and the
    // template "default", which the vault did not have and the request did not name, and asked where to put it.
    @Test
    fun `a folder and a template the request does not name are left out of a new note`() = runTest {
        val empty = ToolContext(
            VAULT,
            emptyList(),
            "creame una nota a partir de esto:\nMartell\nTriptico",
            null
        )

        val result = ChangeTools.createNote.run(
            ToolCall(
                ChangeTools.createNote.name,
                mapOf(
                    "title" to "Martell",
                    "folder" to "Themes",
                    "template" to "default"
                )
            ),
            empty
        )

        assertEquals(
            listOf<Any>(mapOf(ActionField.TITLE to "Martell"), true),
            listOf(
                empty.work.changes
                    .single()
                    .fields,
                "Left out, as the task does not name it: the folder \"Themes\" and the template \"default\"" in
                    result.forModel
            )
        )
    }

    // The same report, an untitled note open: the E4B made "Martell" empty, then wrote it, and the second failed.
    @Test
    fun `a note written after being made empty with the same title takes its place`() = runTest {
        val context = ToolContext(
            VAULT,
            emptyList(),
            "crea una nota con:\nMartell\nTriptico",
            null
        )

        ChangeTools.createNote.run(
            ToolCall(
                ChangeTools.createNote.name,
                mapOf("title" to "Martell")
            ),
            context
        )

        ChangeTools.writeNote.run(
            ToolCall(
                ChangeTools.writeNote.name,
                mapOf("title" to "Martell", "text" to "The list: Triptico.")
            ),
            context
        )

        assertEquals(
            listOf(ActionKind.WRITE_FROM_NOTES),
            context.work.changes.map { it.kind }
        )
    }

    // The same report: the E4B made a note of each line of the text given, each holding all of it.
    @Test
    fun `the text a request gives goes into one new note, not one a line`() = runTest {
        val context = ToolContext(
            VAULT,
            emptyList(),
            "crea una nota con:\nMartell\nTriptico",
            null
        )

        val results = listOf("Martell", "Triptico").map { title ->
            val result = ChangeTools.createNote.run(
                ToolCall(
                    ChangeTools.createNote.name,
                    mapOf("title" to title)
                ),
                context
            )

            result.forModel.substringBefore(".")
        }

        assertEquals(
            listOf("create_note: added", "create_note: not added"),
            results
        )
    }

    // The code review of the fix: the other way round, an empty note took the written one's place.
    @Test
    fun `a note made empty after one written with the same title is not added`() = runTest {
        val context = ToolContext(
            VAULT,
            emptyList(),
            "write a note Martell about the brand",
            null
        )

        ChangeTools.writeNote.run(
            ToolCall(
                ChangeTools.writeNote.name,
                mapOf("title" to "Martell", "text" to "The brand.")
            ),
            context
        )

        ChangeTools.createNote.run(
            ToolCall(
                ChangeTools.createNote.name,
                mapOf("title" to "Martell")
            ),
            context
        )

        assertEquals(
            listOf(ActionKind.WRITE_FROM_NOTES),
            context.work.changes.map { it.kind }
        )
    }

    // The code review of the fix: a task's due date, "mañana" written as a date, was left out as a made-up place.
    @Test
    fun `a due date the task gives in words is kept, only a made-up folder or template is left out`() = runTest {
        val context = ToolContext(
            VAULT,
            listOf(entry("Home.md")),
            "añade la tarea pagar luz a Home para mañana",
            null
        )

        ChangeTools.addTask.run(
            ToolCall(
                ChangeTools.addTask.name,
                mapOf("note" to "Home", "text" to "pagar luz", "due" to "2026-12-06")
            ),
            context
        )

        assertEquals(
            listOf("2026-12-06"),
            context.work.changes.map { step ->
                step[ActionField.DUE]
            }
        )
    }
}
