package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.plan.ActionField
import app.notekea.chat.domain.plan.ActionKind
import app.notekea.chat.domain.plan.PastedText
import app.notekea.chat.domain.plan.PlannedStep
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A new batch written with no context (2026-12-13): a task added to a note, and again to another a follow-up named,
 * was given today as its due day, which nobody asked for. A day the person names keeps it.
 */
class UnaskedDueTest {
    private val task = PlannedStep(
        kind = ActionKind.ADD_TASK,
        fields = mapOf(
            ActionField.NOTE to "Meetings/1-1",
            ActionField.TEXT to "Ask about the demo video",
            ActionField.DUE to "2026-12-13"
        )
    )

    @Test
    fun `a due day the request never names is left out, one it names is kept`() {
        val unnamed = "añade a mi nota 1-1: Ask about the demo video" + PastedText.GOES_ON +
            "ponlo también en la otra"

        val named = "add to my 1-1 note: ask about the demo video, for tomorrow"

        assertEquals(
            expected = listOf(null, "2026-12-13"),
            actual = listOf(unnamed, named).map { request ->
                UnaskedDue.of(steps = listOf(task), task = request).single()[ActionField.DUE]
            }
        )
    }
}
