package app.notekea.chat.presentation.view

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import kotlin.test.Test
import kotlin.test.assertEquals

class LinePlaceLabelTest {
    @Test
    fun `the card names the heading of a line its note writes in several parts, and only then`() {
        val step = ActionStep(ActionKind.CHANGE_LINE, line = "- Water")

        assertEquals(
            listOf("Week › Friday", "Week", "Week"),
            listOf("Friday", "", null).map { placeOf("Week", step.copy(section = it)) }
        )
    }
}
