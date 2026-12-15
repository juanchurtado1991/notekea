package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.plan.ActionField
import app.notekea.chat.domain.plan.ActionKind
import app.notekea.chat.domain.plan.PlannedStep
import kotlin.test.Test
import kotlin.test.assertEquals

/** A note whose text the task gives is kept as written, never written again from the notes. */
class GivenTextTest {
    private val step = PlannedStep(
        kind = ActionKind.WRITE_FROM_NOTES,
        fields = mapOf(ActionField.TITLE to "Vault Overview"),
        notes = listOf("Home")
    )

    // Held-out 12, batch 20f: "ok save that" under the overview was written again from Home, and cut off halfway.
    @Test
    fun `write_note for a text the task gives is told to keep it with create_note`() {
        val kept = "ok save that\n\nYour vault holds 40 notes:\n- Books: Dune, Sapiens"

        val told = ChangeMisuse.givenRewritten(task = kept, step = step).orEmpty()
        val asked = "write a note summing up my books"
        val alone = ChangeMisuse.givenRewritten(task = asked, step = step)

        assertEquals(
            expected = listOf(true, null),
            actual = listOf("create_note" in told, alone)
        )
    }
}
