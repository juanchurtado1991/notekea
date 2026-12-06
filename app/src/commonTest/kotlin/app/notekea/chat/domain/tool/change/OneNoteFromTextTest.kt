package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.loop.frame.FrameCount
import app.notekea.chat.domain.loop.frame.TaskFrame
import app.notekea.chat.domain.plan.ActionField
import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.ToolContext
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A pasted text the task means as one note ("Crea una nota del archivo adjunto") is one note: the E4B's round of
 * 2026-12-05 named a folder only, and the app wrote an index and six notes.
 */
class OneNoteFromTextTest {
    private suspend fun titleOf(count: FrameCount): String? {
        val context = ToolContext(
            vaultPath = VAULT,
            notes = emptyList(),
            task = "Crea una nota del archivo adjunto",
            openNote = null,
            frame = TaskFrame(targets = emptyList(), count = count, candidates = emptyList())
        )

        ChangeTools.notesFromText.run(
            call = ToolCall(
                name = ChangeTools.notesFromText.name,
                arguments = mapOf("folder" to "Arepas")
            ),
            context = context
        )

        return context.work.changes.single()[ActionField.TITLE]
    }

    @Test
    fun `the folder named is the one note's title when the task means one, and stays a folder otherwise`() =
        runTest {
            assertEquals(
                expected = listOf("Arepas", null),
                actual = listOf(
                    titleOf(count = FrameCount.ONE),
                    titleOf(count = FrameCount.SEVERAL)
                )
            )
        }
}
