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
        ActionKind.SET_PROPERTY,
        mapOf(ActionField.PROPERTY to "status", ActionField.VALUE to "done"),
        notes
    )

    @Test
    fun `a change of the open note stays beside one of named notes, notes added to a list correct it`() {
        val open = done(emptyList())
        val ideas = done(listOf("Ideas"))
        val both = done(listOf("Ideas", "Home"))

        assertEquals(
            listOf(null, ideas),
            listOf(
                ChangeChecks.corrected(ideas, listOf(open)),
                ChangeChecks.corrected(both, listOf(ideas))
            )
        )
    }
}
