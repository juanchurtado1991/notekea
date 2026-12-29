package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.actions.CheckPlanUseCase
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

    // Suite 3's web 5 (2026-12-27): one section appended again and again, each time in other words, and all stayed.
    // Until 2026-12-29 what only the earlier one said was lost with no one told: the card lists it.
    @Test
    fun `a section written again under its heading takes the earlier one's place, and the card lists what goes`() = runTest {
        val sections = listOf(
            "## Mint Care\n\n- Water it when the top of the soil dries.\n- Give it half a day of sun.",
            "## Mint Care ##\n\n- Let the top of the pot dry before watering.\n- Four to six hours of light.",
            "\n## Mint Care\n\n### Water\nOnly once the soil feels dry.\n\n### Light\nMorning sun is enough."
        )

        val replies = sections.map { text ->
            replyOf(
                ChangeTools.append,
                context,
                "note" to MARTA,
                "text" to text
            )
        }

        assertEquals(
            listOf(
                listOf(false, true, true),
                sections.takeLast(1).map { it.trim() },
                listOf(
                    "Water it when the top of the soil dries.",
                    "Give it half a day of sun.",
                    "Let the top of the pot dry before watering.",
                    "Four to six hours of light."
                )
            ),
            listOf(
                replies.map { "It replaces the earlier" in it },
                context.work.changes.map { it[ActionField.TEXT]?.trim() },
                shown().single().unsaid
            )
        )
    }

    // A line the later text says too, in its words or nearly, is not gone.
    @Test
    fun `the card lists only the lines no longer said, and none of a text added beside`() = runTest {
        appended(MARTA, "## Notes\n\n- Bring the samples\n- Book the small room")
        appended(MARTA, "## Notes\n\n- Bring the samples and labels\n- Ask for the budget")
        appended(MARTA, "## Agenda\n\n- Review the layout")
        appended(MARTA, "## Agenda\n\n- Review the layout\n- Choose colors, icons, fonts, spacing, shadows, borders")
        assertEquals(listOf(listOf("Book the small room"), emptyList()), shown().map { it.unsaid })
    }

    // The changes as the card shows them.
    private fun shown(): List<ActionStep> =
        CheckPlanUseCase()(context.work.changes, context.notes, null).valueOrNull().orEmpty()

    private companion object {
        const val MARTA = "Meetings/Call with Marta"

        const val REVIEW = "- Review the panel layout before the release review"
    }
}
