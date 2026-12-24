package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.replyOf
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Text whose every line an earlier append to the note holds is not added again. */
class AppendedAgainTest {
    private val context = ToolContext(
        VAULT,
        listOf(entry("Meetings/Call with Marta.md"), entry("Meetings/Kickoff.md")),
        TurnTask("agenda of Call with Marta and Kickoff: go over the inspector panel"),
        null
    )

    private suspend fun appended(note: String, text: String): String = replyOf(
        ChangeTools.append,
        context,
        "note" to note,
        "text" to text
    ).substringBefore(delimiter = ",")
        .substringBefore(".")

    @Test
    fun `text an earlier append to the note holds is not added, other text is`() = runTest {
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
                appended(MARTA, "## Agenda\n\n- Go over the inspector panel"),
                appended(MARTA, "\n- Go over the inspector panel"),
                appended(MARTA, "- Ask about the sidebar\n\n---"),
                appended("Meetings/Kickoff", "- Go over the inspector panel"),
                appended(MARTA, "## Notes\n\n$REVIEW"),
                appended(MARTA, REVIEW),
                appended(MARTA, "---")
            )
        )
    }

    // The shorter of the two took the longer one's place, and what only that one said was lost: the card shows both.
    @Test
    fun `a tip said again in fewer words is added beside the fuller one`() = runTest {
        val tip = "Avoid basil flowering: pinch off the top cluster of leaves for a bushier, more compact plant."

        val shorter = "Pinch off the top cluster of leaves to avoid basil flowering."

        assertEquals(
            listOf(List(2) { "append: added" }, listOf(tip, shorter)),
            listOf(
                listOf(tip, shorter).map { appended(MARTA, it) },
                context.work.changes.map { it[ActionField.TEXT] }
            )
        )
    }

    // The first batch's web 6 (2026-12-15): three books appended, then the first alone, and the card had one.
    @Test
    fun `a correction that leaves lines out is held once, then taken`() = runTest {
        assertEquals(
            listOf("append: added", "append: not added yet", "append: added"),
            listOf(
                appended(MARTA, "- Digital Minimalism\n- Slow Productivity"),
                appended(MARTA, "- Digital Minimalism"),
                appended(MARTA, "- Digital Minimalism")
            )
        )
    }

    private companion object {
        const val MARTA = "Meetings/Call with Marta"

        const val REVIEW = "- Review the panel layout before the release review"
    }
}
