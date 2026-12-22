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
        VAULT,
        listOf(entry("Meetings/Call with Marta.md"), entry("Meetings/Kickoff.md")),
        "agenda of Call with Marta and Kickoff: go over the inspector panel",
        null
    )

    private suspend fun appended(note: String, text: String): String = ChangeTools
        .append
        .run(
            call = ToolCall(
                ChangeTools.append.name,
                mapOf("note" to note, "text" to text)
            ),
            context = context
        ).forModel
        .substringBefore(delimiter = ",")
        .substringBefore(".")

    @Test
    fun `text an earlier append to the note holds is not added, other text is`() = runTest {
        val marta = "Meetings/Call with Marta"

        assertEquals(
            listOf(
                "append: added",
                "append: not added",
                "append: added",
                "append: added",
                "append: added",
                "append: not added",
                "append: added"
            ),
            listOf(
                appended(marta, "## Agenda\n\n- Go over the inspector panel"),
                appended(marta, "\n- Go over the inspector panel"),
                appended(marta, "- Ask about the sidebar\n\n---"),
                appended("Meetings/Kickoff", "- Go over the inspector panel"),
                appended(marta, "## Notes\n\n$REVIEW"),
                appended(marta, REVIEW),
                appended(marta, "---")
            )
        )
    }

    // The first batch's web 6 (2026-12-15): three books appended, then the first alone, and the card had one.
    @Test
    fun `a correction that leaves lines out is held once, then taken`() = runTest {
        val marta = "Meetings/Call with Marta"

        assertEquals(
            listOf("append: added", "append: not added yet", "append: added"),
            listOf(
                appended(marta, "- Digital Minimalism\n- Slow Productivity"),
                appended(marta, "- Digital Minimalism"),
                appended(marta, "- Digital Minimalism")
            )
        )
    }

    private companion object {
        // Long enough to be taken for prose said again, so the earlier append is the one it puts right.
        const val REVIEW = "- Review the panel layout before the release review"
    }
}
