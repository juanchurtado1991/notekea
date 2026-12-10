package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.loop.frame.FrameCount
import app.notekea.chat.domain.loop.frame.FrameTarget
import app.notekea.chat.domain.loop.frame.TaskFrame
import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.ToolContext
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The held-out suite of 2026-12-09: "recuerda que soy alergico al mani" was appended to Home, a note nobody named.
 * Text is added to a note the person points at: named, open, the last answer's, or the one the frame says it means.
 */
class PointedAppendTest {
    // How many changes the proposal holds after text is added to [note] for [task], the frame meaning [framed].
    private suspend fun addedTo(note: String, task: String, framed: String? = null): Int {
        val target = framed?.let { RelativePath(value = "$it.md") }

        val context = ToolContext(
            vaultPath = VAULT,
            notes = listOf("Home.md", "Journal/2026-10-25.md", "Projects/Garden.md").map {
                entry(path = it)
            },
            task = task,
            openNote = null,
            frame = target?.let {
                TaskFrame(
                    targets = listOf(FrameTarget(note = it)),
                    count = FrameCount.ONE,
                    candidates = listOf(it)
                )
            }
        )

        ChangeTools.append.run(
            call = ToolCall(
                name = ChangeTools.append.name,
                arguments = mapOf("note" to note, "text" to "a line")
            ),
            context = context
        )

        return context.work.changes.size
    }

    @Test
    fun `text goes only to a note the task points at, by name or by the frame`() = runTest {
        assertEquals(
            expected = listOf(0, 1, 1),
            actual = listOf(
                addedTo(note = "Home", task = "remember that I am allergic to peanuts"),
                addedTo(
                    note = "Projects/Garden",
                    task = "add to my garden plan that the beds need mulch"
                ),
                addedTo(
                    note = "Journal/2026-10-25",
                    task = "add to my journal of October 25 that I ran 5 km",
                    framed = "Journal/2026-10-25"
                )
            )
        )
    }
}
