package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.loop.frame.FrameCount
import app.notekea.chat.domain.loop.frame.FrameTarget
import app.notekea.chat.domain.loop.frame.TaskFrame
import app.notekea.chat.domain.loop.route.WorkKind
import app.notekea.chat.domain.plan.PastedText
import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.ToolContext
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
        task: String = "ok ponle un total a la tabla"
    ) = ToolContext(
        vaultPath = VAULT,
        notes = listOf("Projects/Budget 2026.md", "Books/Deep Work.md").map { path ->
            entry(path = path)
        },
        task = task,
        openNote = null,
        frame = frame,
        routed = routed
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

    // The first batch's web 6 (2026-12-15): "add them to my reading list", of books found on the web, wrote a note New
    // Books beside the lines added.
    @Test
    fun `from the web, a new note is held once where the message adds to a note it names`() =
        runTest {
            val said = listOf(
                "add them to my budget 2026",
                "save them in a new note beside Budget 2026",
                "make me a note of them",
                // The review of 2026-12-15: a note named as the subject is not one to add to; new books are no new
                // note.
                "write a note about the Budget 2026",
                "find new ones and add them to Budget 2026"
            ).map { message ->
                val task = "search books after Deep Work${PastedText.GOES_ON}$message"

                said(
                    context = contextOf(routed = WorkKind.WEB, task = task),
                    notes = "Books/Deep Work"
                )
            }

            assertEquals(
                expected = listOf(
                    "write_note: not added yet",
                    "write_note: added",
                    "write_note: added",
                    "write_note: added",
                    "write_note: not added yet"
                ),
                actual = said
            )
        }

    // The first batch's web 6 again (2026-12-15): told once, then twice, the model still wrote notes beside the lines
    // added. The review's cases: a note asked for in the message before, or one whose name begins as the target's.
    @Test
    fun `from the web, once the named note has its lines a new one is added only when the words ask for a note`() =
        runTest {
            suspend fun last(request: String, message: String): String {
                val task = "$request${PastedText.GOES_ON}$message"
                val context = contextOf(routed = WorkKind.WEB, task = task)

                val append = ToolCall(
                    name = ChangeTools.append.name,
                    arguments = mapOf("note" to "Projects/Budget 2026", "text" to "- Slow Productivity")
                )

                ChangeTools.append.run(call = append, context = context)

                return List(size = 4) { said(context = context, notes = "Books/Deep Work") }.last()
            }

            val books = "search books after Deep Work"

            assertEquals(
                expected = listOf(REFUSED, REFUSED, ADDED, ADDED, ADDED),
                actual = listOf(
                    last(request = books, message = "add them to my budget 2026"),
                    last(request = books, message = "agrégalos a la nota Budget 2026"),
                    last(
                        request = books,
                        message = "add them to my budget 2026 and make a note of them"
                    ),
                    last(
                        request = books,
                        message = "add them to my budget 2026 and make a note Budget 2026 summary"
                    ),
                    last(
                        request = "$books and make a note of each",
                        message = "and add them to my budget 2026"
                    )
                )
            )
        }

    private companion object {
        const val REFUSED = "write_note: not added"
        const val ADDED = "write_note: added"
    }
}
