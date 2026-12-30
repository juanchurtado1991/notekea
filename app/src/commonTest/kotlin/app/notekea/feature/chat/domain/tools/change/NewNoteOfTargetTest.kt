package app.notekea.feature.chat.domain.tools.change

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.feature.chat.domain.frame.FrameCount
import app.notekea.feature.chat.domain.frame.FrameTarget
import app.notekea.feature.chat.domain.frame.TaskFrame
import app.notekea.feature.chat.domain.model.SaidWords
import app.notekea.feature.chat.domain.model.WordsQuestions
import app.notekea.feature.chat.domain.tools.ToolCall
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.tools.replyOf
import app.notekea.feature.chat.domain.turn.TurnTask
import app.notekea.feature.chat.domain.understand.Asked
import app.notekea.feature.chat.domain.understand.AskedChange
import app.notekea.feature.chat.domain.understand.WorkKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class NewNoteOfTargetTest {
    private val budget = RelativePath("Projects/Budget 2026.md")

    private fun contextOf(
        routed: WorkKind,
        frame: TaskFrame = meaning(false),
        task: String = "ok ponle un total a la tabla",
        reading: Asked? = null,
        note: String = ""
    ) = ToolContext(
        VAULT,
        listOf("Projects/Budget 2026.md", "Books/Deep Work.md").map { path ->
            entry(path)
        },
        TurnTask(task),
        null,
        frame = frame,
        routed = routed,
        reading = reading,
        words = SaidWords(WordsQuestions.NOTE_ASKED to listOf(note))
    )

    private fun meaning(isGuessed: Boolean) = TaskFrame(
        listOf(FrameTarget(budget, isGuessed = isGuessed)),
        FrameCount.ONE,
        listOf(budget)
    )

    private suspend fun said(
        context: ToolContext,
        notes: String,
        tool: ChangeTool = ChangeTools.writeNote
    ): String = replyOf(
        tool,
        context,
        "title" to "Budget Summary",
        "notes" to notes,
        "text" to "the totals"
    ).substringBefore(".")

    @Test
    fun `with no note meant, the note written from is the one to change when only text is asked`() = runTest {
        val none = TaskFrame(
            emptyList(),
            FrameCount.NONE,
            emptyList()
        )

        val said = listOf(AskedChange.ADD_TEXT, AskedChange.NEW_NOTE).map { asked ->
            val context = contextOf(
                WorkKind.ORGANIZE,
                none,
                reading = Asked("", setOf(asked))
            )

            said(context, "Projects/Budget 2026")
        }

        assertEquals(listOf("write_note: not added yet", "write_note: added"), said)
    }

    @Test
    fun `a note from the one an organizing turn means is held once, no other`() = runTest {
        val budgetNote = "Projects/Budget 2026"
        val organizing = contextOf(WorkKind.ORGANIZE)

        assertEquals(
            listOf(
                "write_note: not added yet",
                "write_note: added",
                "write_note: added",
                "write_note: added",
                "create_note: added",
                "write_note: added"
            ),
            listOf(
                said(organizing, budgetNote),
                said(organizing, budgetNote),
                said(contextOf(WorkKind.WRITE), budgetNote),
                said(contextOf(WorkKind.ORGANIZE), "Books/Deep Work"),
                said(
                    contextOf(WorkKind.ORGANIZE),
                    "",
                    ChangeTools.createNote
                ),
                said(contextOf(WorkKind.ORGANIZE, meaning(true)), budgetNote)
            )
        )
    }

    private val added = Asked(
        "",
        setOf(AskedChange.ADD_TEXT),
        place = "to my budget 2026"
    )

    @Test
    fun `from the web, a new note is held once where the request adds to a note it names`() = runTest {
        val asked = listOf(
            added,
            added.copy(changes = setOf(AskedChange.NEW_NOTE)),
            added.copy(place = ""),
            added.copy(place = "to my budget")
        )

        assertEquals(
            listOf("write_note: not added yet", ADDED, ADDED, ADDED),
            asked.map {
                said(contextOf(WorkKind.WEB, reading = it), "Books/Deep Work")
            }
        )
    }

    @Test
    fun `once the named note has its lines a new one is added only when the words ask for a note`() = runTest {
        suspend fun last(note: String, routed: WorkKind = WorkKind.WEB): String {
            val context = contextOf(routed, reading = added, note = note)

            val append = ToolCall(
                ChangeTools.append.name,
                mapOf("note" to "Projects/Budget 2026", "text" to "- Slow Productivity")
            )

            ChangeTools.append.run(append, context)

            val source = if (routed == WorkKind.WEB) {
                "Books/Deep Work"
            } else {
                "Projects/Budget 2026"
            }

            return List(4) { said(context, source) }.last()
        }

        assertEquals(
            listOf(REFUSED, ADDED, REFUSED, REFUSED),
            listOf(
                last(""),
                last("make a note of each"),
                last("", WorkKind.ORGANIZE),
                last("add them to my budget 2026")
            )
        )
    }

    private companion object {
        const val REFUSED = "write_note: not added"
        const val ADDED = "write_note: added"
    }
}
