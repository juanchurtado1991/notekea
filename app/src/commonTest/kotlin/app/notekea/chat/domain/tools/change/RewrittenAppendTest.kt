package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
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

    // Suite3 web 5 (batch 17b, 2026-12-12): one tip added twice, worded twice; a tip of its own stays apart.
    @Test
    fun `text that says again what the earlier said takes its place, text of its own does not`() {
        val first = appended(
            text = "Add a note about preventing basil from flowering: pinch off the top cluster of leaves to " +
                "encourage a bushier, more compact plant."
        )

        val again = appended(
            text = "Pinch off the top cluster of leaves to prevent basil from flowering."
        )

        val other = appended(text = "Water basil early in the morning and keep the soil moist.")

        assertEquals(
            expected = listOf(first, null),
            actual = listOf(
                ChangeChecks.corrected(step = again, changes = listOf(first)),
                ChangeChecks.corrected(step = other, changes = listOf(first))
            )
        )
    }

    // Review of the repeated text (2026-12-12): close items of their own are not one said again.
    @Test
    fun `items alike but of their own stay apart`() {
        val pairs = listOf(
            "Water basil daily in the morning" to "Harvest basil leaves in the morning daily",
            "| Tomato | Water daily | Full sun |" to "| Basil | Water daily | Full sun |",
            "- [ ] Water the tomatoes every morning" to "- [ ] Water the peppers every morning",
            "1. [ ] Water the tomatoes every single morning before work" to
                "1. [ ] Water the peppers every single morning before work",
            "Basil grows best with steady warmth, rich soil and morning light" to
                "Basil grows best with steady warmth, sandy soil and evening shade",
            "Basil needs full sun and regular watering." to
                "[Basil needs full sun](https://x.com/basil-needs-full-sun) regular watering"
        )

        val replaced = pairs.map { (one, other) ->
            ChangeChecks.corrected(
                step = appended(text = other),
                changes = listOf(appended(text = one))
            )
        }

        assertEquals(
            expected = listOf(null, null, null, null, null, null),
            actual = replaced
        )
    }

    // The review of 2026-12-20: a box with no space after it and a link left open stopped counting as items.
    @Test
    fun `a task written with no space after its box and a link left open are items of their own`() {
        val pairs = listOf(
            "- [ ]Water the tomatoes every single morning before work" to
                "- [ ]Water the peppers every single morning before work",
            "Water the tomatoes every single morning before work, see [[Garden plan" to
                "Water the peppers every single morning before work, see [[Garden plan"
        )

        val replaced = pairs.map { (one, other) ->
            ChangeChecks.corrected(
                step = appended(text = other),
                changes = listOf(appended(text = one))
            )
        }

        assertEquals(
            expected = listOf(null, null),
            actual = replaced
        )
    }

    // Review of #240: links, times, dates and a one-word label are each their own line.
    @Test
    fun `lines whose start is a link, a time, a date or a short label stay apart`() {
        val pairs = listOf(
            "https://a.com/x" to "https://b.com/y",
            "10:30 call with Ana" to "10:45 standup",
            "2026-12-10: bought milk" to "2026-12-10: called Ana",
            "Note: buy soil" to "Note: water the basil"
        )

        val replaced = pairs.map { (one, other) ->
            ChangeChecks.corrected(
                step = appended(text = other),
                changes = listOf(appended(text = one))
            )
        }

        assertEquals(
            expected = listOf(null, null, null, null),
            actual = replaced
        )
    }
}
