package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.loop.frame.FrameCount
import app.notekea.chat.domain.loop.frame.FrameTarget
import app.notekea.chat.domain.loop.frame.TaskFrame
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
 * The user suite of 2026-12-09: "now format that note with a table", after a summary of Dune was written, rewrote
 * Books/Dune itself. A whole note is written again only when the person points at it.
 */
class PointedRewriteTest {
    private val told = mutableListOf<String>()

    private suspend fun rewrittenOf(note: String): Int {
        val dune = RelativePath(value = "Books/Dune.md")

        // The frame's model guessed Dune, as in the probe: a guess is no pointing.
        val context = ToolContext(
            vaultPath = VAULT,
            notes = listOf("Books/Dune.md", "Books/Summary of Dune.md").map { entry(path = it) },
            // Joined to the request it goes on with, as the router does: Dune is named there, not in the message.
            task = "summarize my Dune note in a new note${PastedText.GOES_ON}now format that note with a table",
            openNote = null,
            frame = TaskFrame(
                targets = listOf(FrameTarget(note = dune)),
                count = FrameCount.ONE,
                candidates = listOf(dune)
            ),
            lastNotes = listOf("Summary of Dune")
        )

        told += ChangeTools
            .rewriteNote
            .run(
                call = ToolCall(
                    name = ChangeTools.rewriteNote.name,
                    arguments = mapOf("note" to note, "text" to "a table of its points")
                ),
                context = context
            )
            .forModel

        return context.work.changes.size
    }

    @Test
    fun `the note just written is rewritten, never the one it was written from`() = runTest {
        val done =
            listOf(rewrittenOf(note = "Books/Summary of Dune"), rewrittenOf(note = "Books/Dune"))

        assertEquals(
            expected = listOf<Any>(1, 0, true),
            actual = done + ("is Books/Summary of Dune: rewrite_note that one" in told.last())
        )
    }
}
