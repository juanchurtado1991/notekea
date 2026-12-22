package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.frame.FrameCount
import app.notekea.chat.domain.frame.FrameTarget
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.writing.PastedText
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
        val dune = RelativePath("Books/Dune.md")

        // The frame's model guessed Dune, as in the probe: a guess is no pointing.
        val paths = listOf("Books/Dune.md", "Books/Summary of Dune.md") + others

        val context = ToolContext(
            VAULT,
            paths.map { entry(it) },
            // Joined to the request it goes on with, as the router does: Dune is named there, not in the message.
            "summarize my Dune note in a new note${PastedText.GOES_ON}now format that note with a table",
            null,
            frame = TaskFrame(
                listOf(FrameTarget(dune)),
                FrameCount.ONE,
                listOf(dune)
            ),
            lastNotes = lastNotes
        )

        told += ChangeTools
            .rewriteNote
            .run(
                ToolCall(
                    ChangeTools.rewriteNote.name,
                    mapOf("note" to note, "text" to "a table of its points")
                ),
                context
            ).forModel

        return context.work.changes.size
    }

    @Test
    fun `the note just written is rewritten, never the one it was written from`() = runTest {
        val done = listOf(rewrittenOf("Books/Summary of Dune"), rewrittenOf("Books/Dune"))

        assertEquals(
            listOf<Any>(1, 0, true),
            done + ("is Books/Summary of Dune: rewrite_note that one" in told.last())
        )
    }

    @Test
    fun `the refusal names no chart, and no path a name two notes share could mean`() = runTest {
        rewrittenOf(
            "Books/Dune",
            lastNotes = listOf("Plan.canvas", "Summary of Dune")
        )

        rewrittenOf("Books/Dune", listOf("Archive/Summary of Dune.md"))

        assertEquals(
            listOf("is Books/Summary of Dune:", "is Summary of Dune:"),
            told.map { Regex(pattern = "is [^.]+:").find(it)?.value }
        )
    }
}
