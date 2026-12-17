package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.loop.frame.FrameCount
import app.notekea.chat.domain.loop.frame.FrameTarget
import app.notekea.chat.domain.loop.frame.TaskFrame
import app.notekea.chat.domain.loop.route.Asked
import app.notekea.chat.domain.loop.route.AskedChange
import app.notekea.chat.domain.loop.route.WorkKind
import app.notekea.chat.domain.plan.PastedText
import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.ToolContext
import app.notekea.chat.domain.tool.words.SaidWords
import app.notekea.chat.domain.tool.words.WordsQuestions
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Held-out 2 (batches 13 to 17g, 2026-12-13): "ok ponle un total a la tabla", organizing Budget 2026, wrote a new
 * note Budget Summary from it. A new note where the turn organizes the one note it means is held once.
 */
class NewNoteOfTargetTest {
    private val budget = RelativePath(value = "Projects/Budget 2026.md")

    private fun contextOf(
        routed: WorkKind,
        frame: TaskFrame = meaning(isGuessed = false),
        task: String = "ok ponle un total a la tabla",
        reading: Asked? = null,
        note: String = ""
    ) = ToolContext(
        vaultPath = VAULT,
        notes = listOf("Projects/Budget 2026.md", "Books/Deep Work.md").map { path ->
            entry(path = path)
        },
        task = task,
        openNote = null,
        frame = frame,
        routed = routed,
        reading = reading,
        words = SaidWords(WordsQuestions.NOTE_ASKED to listOf(note))
    )

    private fun meaning(isGuessed: Boolean) = TaskFrame(
        targets = listOf(FrameTarget(note = budget, isGuessed = isGuessed)),
        count = FrameCount.ONE,
        candidates = listOf(budget)
    )

    private suspend fun said(
        context: ToolContext,
        notes: String,
        tool: ChangeTool = ChangeTools.writeNote
    ): String {
        val call = ToolCall(
            name = tool.name,
            arguments = mapOf("title" to "Budget Summary", "notes" to notes, "text" to "the totals")
        )

        return tool
            .run(call = call, context = context)
            .forModel
            .substringBefore(delimiter = ".")
    }

    // Held-out 2 again (2026-12-16): the frame meant no note, and the total asked of the table was a note of its own.
    @Test
    fun `with no note meant, the note written from is the one to change when only text is asked`() =
        runTest {
            val none = TaskFrame(
                targets = emptyList(),
                count = FrameCount.NONE,
                candidates = emptyList()
            )

            val said = listOf(AskedChange.ADD_TEXT, AskedChange.NEW_NOTE).map { asked ->
                val context = contextOf(
                    routed = WorkKind.ORGANIZE,
                    frame = none,
                    reading = Asked(web = "", changes = setOf(asked))
                )

                said(context = context, notes = "Projects/Budget 2026")
            }

            assertEquals(
                expected = listOf("write_note: not added yet", "write_note: added"),
                actual = said
            )
        }

    @Test
    fun `a note from the one an organizing turn means is held once, no other`() = runTest {
        val budgetNote = "Projects/Budget 2026"
        val organizing = contextOf(routed = WorkKind.ORGANIZE)

        assertEquals(
            expected = listOf(
                "write_note: not added yet",
                "write_note: added",
                "write_note: added",
                "write_note: added",
                "create_note: added",
                "write_note: added"
            ),
            actual = listOf(
                said(context = organizing, notes = budgetNote),
                said(context = organizing, notes = budgetNote),
                said(context = contextOf(routed = WorkKind.WRITE), notes = budgetNote),
                said(context = contextOf(routed = WorkKind.ORGANIZE), notes = "Books/Deep Work"),
                said(
                    context = contextOf(routed = WorkKind.ORGANIZE),
                    notes = "",
                    tool = ChangeTools.createNote
                ),
                said(
                    context = contextOf(
                        routed = WorkKind.ORGANIZE,
                        frame = meaning(isGuessed = true)
                    ),
                    notes = budgetNote
                )
            )
        )
    }

    private val added = Asked(
        web = "",
        changes = setOf(AskedChange.ADD_TEXT),
        place = "to my budget 2026"
    )

    // The first batch's web 6 (2026-12-15): "add them to my reading list", of books found on the web, wrote a note New
    // Books beside the lines added. A note asked for, or one there is named as the subject, holds nothing.
    @Test
    fun `from the web, a new note is held once where the request adds to a note it names`() =
        runTest {
            val asked = listOf(
                added,
                added.copy(changes = setOf(AskedChange.NEW_NOTE)),
                added.copy(place = ""),
                added.copy(place = "to my budget")
            )

            assertEquals(
                expected = listOf("write_note: not added yet", ADDED, ADDED, ADDED),
                actual = asked.map {
                    said(
                        context = contextOf(routed = WorkKind.WEB, reading = it),
                        notes = "Books/Deep Work"
                    )
                }
            )
        }

    // The same batch again (2026-12-15): told once, then twice, the model still wrote notes beside the lines added.
    @Test
    fun `once the named note has its lines a new one is added only when the words ask for a note`() =
        runTest {
            suspend fun last(note: String, routed: WorkKind = WorkKind.WEB): String {
                val context = contextOf(routed = routed, reading = added, note = note)

                val append = ToolCall(
                    name = ChangeTools.append.name,
                    arguments = mapOf("note" to "Projects/Budget 2026", "text" to "- Slow Productivity")
                )

                ChangeTools.append.run(call = append, context = context)

                val source = if (routed == WorkKind.WEB) {
                    "Books/Deep Work"
                } else {
                    "Projects/Budget 2026"
                }

                return List(size = 4) { said(context = context, notes = source) }.last()
            }

            assertEquals(
                expected = listOf(REFUSED, ADDED, REFUSED, REFUSED),
                actual = listOf(
                    last(note = ""),
                    last(note = "make a note of each"),
                    last(note = "", routed = WorkKind.ORGANIZE),
                    last(note = "add them to my budget 2026")
                )
            )
        }

    private companion object {
        const val REFUSED = "write_note: not added"
        const val ADDED = "write_note: added"
    }
}
