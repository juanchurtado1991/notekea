package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.loop.frame.FrameCount
import app.notekea.chat.domain.loop.frame.FrameTarget
import app.notekea.chat.domain.loop.frame.TaskFrame
import app.notekea.chat.domain.loop.route.WorkKind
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

    private suspend fun said(routed: WorkKind, notes: String): String {
        val context = ToolContext(
            vaultPath = VAULT,
            notes = listOf("Projects/Budget 2026.md", "Books/Deep Work.md").map { path ->
                entry(path = path)
            },
            task = "ok ponle un total a la tabla",
            openNote = null,
            frame = TaskFrame(
                targets = listOf(FrameTarget(note = budget)),
                count = FrameCount.ONE,
                candidates = listOf(budget)
            ),
            routed = routed
        )

        val call = ToolCall(
            name = ChangeTools.writeNote.name,
            arguments = mapOf("title" to "Budget Summary", "notes" to notes, "text" to "the totals")
        )

        return ChangeTools
            .writeNote
            .run(call = call, context = context)
            .forModel
            .substringBefore(delimiter = ".")
    }

    @Test
    fun `a new note from the note an organizing turn means is held, one asked to write or of other notes is not`() =
        runTest {
            assertEquals(
                expected = listOf("write_note: not added yet", "write_note: added", "write_note: added"),
                actual = listOf(
                    said(routed = WorkKind.ORGANIZE, notes = "Projects/Budget 2026"),
                    said(routed = WorkKind.WRITE, notes = "Projects/Budget 2026"),
                    said(routed = WorkKind.ORGANIZE, notes = "Books/Deep Work")
                )
            )
        }
}
