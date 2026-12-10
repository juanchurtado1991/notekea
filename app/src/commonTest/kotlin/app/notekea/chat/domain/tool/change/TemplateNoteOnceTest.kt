package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.plan.ActionKind
import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.ToolContext
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The third held-out batch, 2026-12-10: "new meeting note … use my meeting template" made the note from the template,
 * then wrote a second one beside it, its title but for a word. A note made from a template is written once.
 */
class TemplateNoteOnceTest {
    private suspend fun kinds(written: String): List<ActionKind> {
        val context = ToolContext(
            vaultPath = VAULT,
            notes = listOf("Templates/Meeting.md", "Meetings/1-1 Ana.md").map { entry(path = it) },
            task = "new meeting note for a call with Marta about the sidebar, use my meeting template",
            openNote = null
        )

        ChangeTools.createNote.run(
            call = ToolCall(
                name = ChangeTools.createNote.name,
                arguments = mapOf(
                    "title" to "Meeting: Call with Marta about the sidebar",
                    "folder" to "Meetings",
                    "template" to "Templates/Meeting"
                )
            ),
            context = context
        )

        ChangeTools.writeNote.run(
            call = ToolCall(
                name = ChangeTools.writeNote.name,
                arguments = mapOf("title" to written, "notes" to "Meetings/1-1 Ana", "text" to "the call")
            ),
            context = context
        )

        return context.work.changes.map { it.kind }
    }

    @Test
    fun `a note made from a template is not written again beside it, another note is`() = runTest {
        assertEquals(
            expected = listOf(
                listOf(ActionKind.CREATE_NOTE),
                listOf(ActionKind.CREATE_NOTE, ActionKind.WRITE_FROM_NOTES)
            ),
            actual = listOf(
                kinds(written = "Call with Marta about the sidebar"),
                kinds(written = "Questions for Ana")
            )
        )
    }
}
