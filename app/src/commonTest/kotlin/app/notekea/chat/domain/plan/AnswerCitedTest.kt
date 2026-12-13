package app.notekea.chat.domain.plan

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Suite3 web 5 (2026-12-13): "actually add it to my garden plan instead" of a web answer whose tips each cite their
 * page appended the tips with no link. A line the answer backs gets its page's link; a line of its own does not.
 */
class AnswerCitedTest {
    @Test
    fun `text appended from the last answer cites the page each line came from`() {
        val step = PlannedStep(
            kind = ActionKind.APPEND_TEXT,
            fields = mapOf(
                ActionField.NOTE to "Projects/Garden plan",
                ActionField.TEXT to "- Remove blossoms as soon as they are spotted, before the leaves turn " +
                    "bitter.\n- Water the beds on Sundays."
            )
        )

        val cited = AnswerCited.of(steps = listOf(step), answer = ANSWER).single()

        assertEquals(
            expected = "- Remove blossoms as soon as they are spotted, before the leaves turn bitter. " +
                "([basil.org](https://basil.org/blooms))\n- Water the beds on Sundays.",
            actual = cited[ActionField.TEXT]
        )
    }

    @Test
    fun `an answer that cites no page leaves the text as it is`() {
        val step = PlannedStep(
            kind = ActionKind.APPEND_TEXT,
            fields = mapOf(ActionField.TEXT to "- Remove blossoms as soon as they are spotted.")
        )

        assertEquals(
            expected = listOf(step),
            actual = AnswerCited.of(
                steps = listOf(step),
                answer = "Remove blossoms as soon as they are spotted."
            )
        )
    }

    // The review of 2026-12-13: a task's date and a block id end their line; a link after them cuts them off.
    @Test
    fun `a task and a line a block id ends are not cited`() {
        val text =
            "- [ ] Remove blossoms as soon as they are spotted, before the leaves turn bitter\n" +
                "Remove blossoms as soon as they are spotted, before the leaves turn bitter ^tip"

        val step = PlannedStep(
            kind = ActionKind.APPEND_TEXT,
            fields = mapOf(ActionField.TEXT to text)
        )

        assertEquals(
            expected = text,
            actual = AnswerCited
                .of(steps = listOf(step), answer = ANSWER)
                .single()[ActionField.TEXT]
        )
    }

    private companion object {
        const val ANSWER =
            "1. **Remove blossoms** as soon as they are spotted to keep the leaves from turning bitter " +
                "([basil.org](https://basil.org/blooms)).\n2. **Pinch** the top leaves of young plants " +
                "([herbs.net](https://herbs.net/pinch))."
    }
}
