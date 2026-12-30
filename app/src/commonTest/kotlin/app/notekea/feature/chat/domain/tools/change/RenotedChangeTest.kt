package app.notekea.feature.chat.domain.tools.change

import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.PlannedStep
import kotlin.test.Test
import kotlin.test.assertEquals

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
            listOf(ChangeChecks.corrected(ideas, listOf(open)), ChangeChecks.corrected(both, listOf(ideas)))
        )
    }
}
