package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.plan.ActionField
import app.notekea.chat.domain.plan.ActionKind
import app.notekea.chat.domain.plan.PlannedStep
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The Mac's web probe of 2026-12-07: a pomodoro research was appended twelve times to one note, each a little
 * different. Text added to a note again, starting as before, takes the earlier one's place; other text is its own.
 */
class RewrittenAppendTest {
    private fun appended(text: String) = PlannedStep(
        kind = ActionKind.APPEND_TEXT,
        fields = mapOf(ActionField.NOTE to "Ideas/Pomodoro", ActionField.TEXT to text)
    )

    @Test
    fun `text added again as it started takes the earlier one's place, other text does not`() {
        val first = appended(text = "Beneficios de la técnica Pomodoro:\n- menos distracciones")
        val again = appended(text = "Beneficios de la técnica Pomodoro:\n- más foco\n- pausas")
        val other = appended(text = "Fuentes:\n- https://es.wikipedia.org/wiki/Técnica_Pomodoro")

        assertEquals(
            expected = listOf(first, null),
            actual = listOf(
                ChangeChecks.corrected(step = again, changes = listOf(first)),
                ChangeChecks.corrected(step = other, changes = listOf(first))
            )
        )
    }

    // The third held-out batch, 2026-12-10: one line each time, the label the same and the rest a little different.
    @Test
    fun `a line added again under the same label takes the earlier one's place`() {
        val first = appended(text = "Basil care tips: Provide adequate light")
        val again = appended(text = "Basil care tips: Maintain optimal temperature")

        assertEquals(
            expected = first,
            actual = ChangeChecks.corrected(step = again, changes = listOf(first))
        )
    }
}
