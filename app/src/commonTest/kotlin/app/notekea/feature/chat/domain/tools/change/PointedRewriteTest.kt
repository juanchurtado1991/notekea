package app.notekea.feature.chat.domain.tools.change

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.feature.chat.domain.frame.FrameCount
import app.notekea.feature.chat.domain.frame.FrameTarget
import app.notekea.feature.chat.domain.frame.TaskFrame
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.tools.replyOf
import app.notekea.feature.chat.domain.turn.TurnTask
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class PointedRewriteTest {
    private val told = mutableListOf<String>()

    private suspend fun rewrittenOf(
        note: String,
        others: List<String> = emptyList(),
        lastNotes: List<String> = listOf("Books/Summary of Dune")
    ): Int {
        val dune = RelativePath("Books/Dune.md")

        val paths = listOf("Books/Dune.md", "Books/Summary of Dune.md") + others

        val context = ToolContext(
            VAULT,
            paths.map { entry(it) },
            TurnTask("summarize my Dune note in a new note").goingOn("now format that note with a table"),
            null,
            frame = TaskFrame(
                listOf(FrameTarget(dune)),
                FrameCount.ONE,
                listOf(dune)
            ),
            lastNotes = lastNotes
        )

        told += replyOf(ChangeTools.rewriteNote, context, "note" to note, "text" to "a table of its points")

        return context.work.changes.size
    }

    @Test
    fun `the note just written is rewritten, never the one it was written from`() = runTest {
        val done = listOf(rewrittenOf("Books/Summary of Dune"), rewrittenOf("Books/Dune"))

        assertEquals(listOf<Any>(1, 0, true), done + ("is Books/Summary of Dune: rewrite_note that one" in told.last()))
    }

    @Test
    fun `the refusal names no chart, and the very note written when two share its name`() = runTest {
        rewrittenOf("Books/Dune", lastNotes = listOf("Plan.canvas", "Books/Summary of Dune"))

        rewrittenOf("Books/Dune", listOf("Archive/Summary of Dune.md"))

        assertEquals(
            listOf("is Books/Summary of Dune:", "is Books/Summary of Dune:"),
            told.map { Regex(pattern = "is [^.]+:").find(it)?.value }
        )
    }
}
