package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The code review of 2026-12-11: "mark this note and Ideas as done" set the status of the open note (no note named)
 * and then of Ideas; the second took the first's place, and the open note was left out of the card.
 */
class RenotedChangeTest {
    private fun done(notes: List<String>) = PlannedStep(
        kind = ActionKind.SET_PROPERTY,
        fields = mapOf(ActionField.PROPERTY to "status", ActionField.VALUE to "done"),
        notes = notes
    )

    @Test
    fun `a change of the open note stays beside one of named notes, notes added to a list correct it`() {
        val open = done(notes = emptyList())
        val ideas = done(notes = listOf("Ideas"))
        val both = done(notes = listOf("Ideas", "Home"))

        assertEquals(
            expected = listOf(null, ideas),
            actual = listOf(
                ChangeChecks.corrected(step = ideas, changes = listOf(open)),
                ChangeChecks.corrected(step = both, changes = listOf(ideas))
            )
        )
    }
}
