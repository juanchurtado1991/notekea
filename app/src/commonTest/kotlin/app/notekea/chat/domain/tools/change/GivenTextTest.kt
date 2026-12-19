package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.writing.PastedText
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
        val answer = "Your vault holds 40 notes:\n- Books: Dune, Sapiens"
        val kept = "ok save that${PastedText.KEPT}$answer"

        val told = ChangeMisuse.givenRewritten(task = kept, step = step).orEmpty()
        // The review: a file attached is written from, its text no note to keep as it is.
        val asked = "write a note summing up this file\n\nChapter 1. The desert planet."
        val alone = ChangeMisuse.givenRewritten(task = asked, step = step)

        assertEquals(
            expected = listOf(true, null),
            actual = listOf("create_note" in told, alone)
        )
    }
}
