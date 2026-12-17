package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.plan.ActionField
import app.notekea.chat.domain.plan.ActionKind
import app.notekea.chat.domain.plan.PlannedStep
import app.notekea.chat.domain.tool.ToolContext
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import kotlin.test.Test
import kotlin.test.assertEquals

/** What "add them" means is everything the last answer named (the first batch's web 6, 2026-12-16). */
class AnswerItemsLostTest {
    private val answer =
        "After *Deep Work*:\n* **Digital Minimalism** (2019)\n* **Slow Productivity** (2024)\n" +
            "He also published **The Time-Block Planner** (2020)."

    private fun contextOf(answer: String?) = ToolContext(
        vaultPath = VAULT,
        notes = emptyList(),
        task = "add them to my reading list",
        openNote = null,
        lastAnswer = answer
    )

    private fun heldOf(text: String, context: ToolContext): Boolean = AnswerItemsLost.heldOf(
        step = PlannedStep(
            kind = ActionKind.APPEND_TEXT,
            fields = mapOf(ActionField.TEXT to text)
        ),
        context = context
    ) != null

    @Test
    fun `what the last answer named and the text leaves out is told once`() {
        val two = "- Digital Minimalism (2019)\n- Slow Productivity (2024)"
        val context = contextOf(answer = answer)

        assertEquals(
            expected = listOf(true, false, false, false, false),
            actual = listOf(
                heldOf(text = two, context = context),
                heldOf(text = two, context = context),
                heldOf(
                    text = "$two\n- The Time-Block Planner",
                    context = contextOf(answer = answer)
                ),
                heldOf(text = "- Digital Minimalism", context = contextOf(answer = answer)),
                heldOf(text = two, context = contextOf(answer = null))
            )
        )
    }
}
