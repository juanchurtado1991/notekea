package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.ToolContext
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Held-out case 20 (12B Q3, 2026-12-10): "agenda: go over the inspector panel" called write_note on the meeting note
 * made a turn before, five times, and the card failed when applied. A note written under a taken title is refused.
 */
class WrittenNoteTakenTest {
    @Test
    fun `a note written from others under a note's title is refused, pointed at changing that note`() = runTest {
        val context = ToolContext(
            vaultPath = VAULT,
            notes = listOf("Meeting with Marta.md", "Meetings/Vendor call.md").map {
                entry(path = it)
            },
            task = "agenda: go over the inspector panel",
            openNote = null
        )

        val result = ChangeTools.writeNote.run(
            call = ToolCall(
                name = ChangeTools.writeNote.name,
                arguments = mapOf(
                    "title" to "Meeting with Marta",
                    "notes" to "Meetings/Vendor call",
                    "text" to "The meeting note with the agenda: go over the inspector panel"
                )
            ),
            context = context
        )

        val said = "A note \"Meeting with Marta\" is already there. To change it, use append, add_task, " +
            "set_property or rewrite_note on it"

        assertEquals(
            expected = true to 0,
            actual = (said in result.forModel) to context.work.changes.size
        )
    }
}
