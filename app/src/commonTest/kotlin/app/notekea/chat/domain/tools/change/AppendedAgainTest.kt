package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Held-out 20 (batch 17h, 2026-12-13): "agenda: go over the inspector panel" was added under Agenda, then the same item
 * again, at the note's end under Decisions. Text whose every line an earlier append to the note holds is not added.
 */
class AppendedAgainTest {
    private val context = ToolContext(
        vaultPath = VAULT,
        notes = listOf(entry(path = "Meetings/Call with Marta.md"), entry(path = "Meetings/Kickoff.md")),
        task = "agenda of Call with Marta and Kickoff: go over the inspector panel",
        openNote = null
    )

    private suspend fun appended(note: String, text: String): String = ChangeTools
        .append
        .run(
            call = ToolCall(
                name = ChangeTools.append.name,
                arguments = mapOf("note" to note, "text" to text)
            ),
            context = context
        )
        .forModel
        .substringBefore(delimiter = ",")
        .substringBefore(delimiter = ".")

    @Test
    fun `text an earlier append to the note holds is not added, other text is`() = runTest {
        val marta = "Meetings/Call with Marta"

        assertEquals(
            expected = listOf(
                "append: added",
                "append: not added",
                "append: added",
                "append: added",
                "append: added",
                "append: not added",
                "append: added"
            ),
            actual = listOf(
                appended(note = marta, text = "## Agenda\n\n- Go over the inspector panel"),
                appended(note = marta, text = "\n- Go over the inspector panel"),
                appended(note = marta, text = "- Ask about the sidebar\n\n---"),
                appended(note = "Meetings/Kickoff", text = "- Go over the inspector panel"),
                appended(note = marta, text = "## Notes\n\n$REVIEW"),
                appended(note = marta, text = REVIEW),
                appended(note = marta, text = "---")
            )
        )
    }

    // The first batch's web 6 (2026-12-15): three books appended, then the first alone, and the card had one.
    @Test
    fun `a correction that leaves lines out is held once, then taken`() = runTest {
        val marta = "Meetings/Call with Marta"

        assertEquals(
            expected = listOf("append: added", "append: not added yet", "append: added"),
            actual = listOf(
                appended(note = marta, text = "- Digital Minimalism\n- Slow Productivity"),
                appended(note = marta, text = "- Digital Minimalism"),
                appended(note = marta, text = "- Digital Minimalism")
            )
        )
    }

    private companion object {
        // Long enough to be taken for prose said again, so the earlier append is the one it puts right.
        const val REVIEW = "- Review the panel layout before the release review"
    }
}
