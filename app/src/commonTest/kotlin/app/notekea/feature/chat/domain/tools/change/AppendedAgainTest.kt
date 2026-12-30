package app.notekea.feature.chat.domain.tools.change

import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.actions.CheckPlanUseCase
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.tools.replyOf
import app.notekea.feature.chat.domain.turn.TurnTask
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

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

    @Test
    fun `a tip said again in fewer words is added beside the fuller one`() = runTest {
        val tip = "Avoid basil flowering: pinch off the top cluster of leaves for a bushier, more compact plant."

        val shorter = "Pinch off the top cluster of leaves to avoid basil flowering."

        assertEquals(
            listOf(List(2) { "append: added" }, listOf(tip, shorter)),
            listOf(listOf(tip, shorter).map { appended(MARTA, it) }, context.work.changes.map { it[ActionField.TEXT] })
        )
    }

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

    @Test
    fun `a section written again takes the earlier one's place, and the card lists what goes`() = runTest {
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

    @Test
    fun `the card lists only the lines no longer said, and none of a text added beside`() = runTest {
        appended(MARTA, "## Notes\n\n- Bring the samples\n- Book the small room")
        appended(MARTA, "## Notes\n\n- Bring the samples and labels\n- Ask for the budget")
        appended(MARTA, "## Agenda\n\n- Review the layout")
        appended(MARTA, "## Agenda\n\n- Review the layout\n- Choose colors, icons, fonts, spacing, shadows, borders")
        assertEquals(listOf(listOf("Book the small room"), emptyList()), shown().map { it.unsaid })
    }

    private fun shown(): List<ActionStep> =
        CheckPlanUseCase()(context.work.changes, context.notes, null).valueOrNull().orEmpty()

    private companion object {
        const val MARTA = "Meetings/Call with Marta"

        const val REVIEW = "- Review the panel layout before the release review"
    }
}
