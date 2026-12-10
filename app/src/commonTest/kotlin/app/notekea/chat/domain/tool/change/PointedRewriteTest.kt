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

    private suspend fun rewrittenOf(
        note: String,
        others: List<String> = emptyList(),
        lastNotes: List<String> = listOf("Summary of Dune")
    ): Int {
        val dune = RelativePath(value = "Books/Dune.md")

        // The frame's model guessed Dune, as in the probe: a guess is no pointing.
        val paths = listOf("Books/Dune.md", "Books/Summary of Dune.md") + others

        val context = ToolContext(
            vaultPath = VAULT,
            notes = paths.map { entry(path = it) },
            // Joined to the request it goes on with, as the router does: Dune is named there, not in the message.
            task = "summarize my Dune note in a new note${PastedText.GOES_ON}now format that note with a table",
            openNote = null,
            frame = TaskFrame(
                targets = listOf(FrameTarget(note = dune)),
                count = FrameCount.ONE,
                candidates = listOf(dune)
            ),
            lastNotes = lastNotes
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

    @Test
    fun `the refusal names no chart, and no path a name two notes share could mean`() = runTest {
        rewrittenOf(
            note = "Books/Dune",
            lastNotes = listOf("Plan.canvas", "Summary of Dune")
        )

        rewrittenOf(note = "Books/Dune", others = listOf("Archive/Summary of Dune.md"))

        assertEquals(
            expected = listOf("is Books/Summary of Dune:", "is Summary of Dune:"),
            actual = told.map { Regex(pattern = "is [^.]+:").find(it)?.value }
        )
    }
}
