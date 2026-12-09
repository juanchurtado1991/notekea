package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.ToolContext
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The user suite of 2026-12-09: "now format that note with a table", after a summary of Dune was written, rewrote
 * Books/Dune itself. A whole note is written again only when the person points at it.
 */
class PointedRewriteTest {
    private suspend fun rewrittenOf(note: String): Int {
        val context = ToolContext(
            vaultPath = VAULT,
            notes = listOf("Books/Dune.md", "Books/Summary of Dune.md").map { entry(path = it) },
            task = "now format that note with a table",
            openNote = null,
            lastNotes = listOf("Summary of Dune")
        )

        ChangeTools.rewriteNote.run(
            call = ToolCall(
                name = ChangeTools.rewriteNote.name,
                arguments = mapOf("note" to note, "text" to "a table of its points")
            ),
            context = context
        )

        return context.work.changes.size
    }

    @Test
    fun `the note just written is rewritten, never the one it was written from`() = runTest {
        assertEquals(
            expected = listOf(1, 0),
            actual = listOf(rewrittenOf(note = "Books/Summary of Dune"), rewrittenOf(note = "Books/Dune"))
        )
    }
}
