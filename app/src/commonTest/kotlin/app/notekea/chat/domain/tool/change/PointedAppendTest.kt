package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.loop.frame.FrameCount
import app.notekea.chat.domain.loop.frame.FrameTarget
import app.notekea.chat.domain.loop.frame.TaskFrame
import app.notekea.chat.domain.plan.ActionKind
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
 * Text is added to a note the person points at: named, open, the last answer's, the frame's, or one the turn made.
 */
class PointedAppendTest {
    // How many changes the proposal holds after text is added to [note] for [task], the frame meaning [framed].
    private suspend fun addedTo(
        note: String,
        task: String,
        framed: String? = null,
        made: String? = null
    ): Int {
        val target = framed?.let { RelativePath(value = "$it.md") }

        val context = ToolContext(
            vaultPath = VAULT,
            notes = listOf(
                "Home.md",
                "Journal/2026-10-25.md",
                "Projects/Garden.md",
                "Ideas de negocio.md"
            ).map { entry(path = it) },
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

        made?.let {
            ChangeTools.createNote.run(
                call = ToolCall(
                    name = ChangeTools.createNote.name,
                    arguments = mapOf("title" to it)
                ),
                context = context
            )
        }

        ChangeTools.append.run(
            call = ToolCall(
                name = ChangeTools.append.name,
                arguments = mapOf("note" to note, "text" to "a line")
            ),
            context = context
        )

        return context.work.changes.count { it.kind == ActionKind.APPEND_TEXT }
    }

    @Test
    fun `text goes only to a note the task points at, by name or by the frame`() = runTest {
        assertEquals(
            expected = listOf(0, 1, 1, 1),
            actual = listOf(
                addedTo(note = "Home", task = "remember that I am allergic to peanuts"),
                addedTo(
                    note = "Projects/Garden",
                    task = "add to my garden plan that the beds need mulch"
                ),
                addedTo(
                    note = "Journal/2026-10-25",
                    task = "add to today's journal that I ran 5 km",
                    framed = "Journal/2026-10-25"
                ),
                addedTo(
                    note = "Shopping list",
                    task = "make a note for my shopping and write milk in it",
                    made = "Shopping list"
                )
            )
        )
    }

    // The code review of 2026-12-11: a note counted as named by a part of a word ("Home" in "homework") or a word
    // of two letters ("de", also inside "verde").
    @Test
    fun `a note is named by whole words of its name, never by a part of a word or a two-letter one`() =
        runTest {
            assertEquals(
                expected = listOf(0, 0, 1),
                actual = listOf(
                    addedTo(note = "Home", task = "add to my homework that the essay is due"),
                    addedTo(
                        note = "Ideas de negocio",
                        task = "recuerda que mi color favorito es el verde"
                    ),
                    addedTo(
                        note = "Ideas de negocio",
                        task = "agrega a mis ideas de negocio una tienda de café"
                    )
                )
            )
        }
}
