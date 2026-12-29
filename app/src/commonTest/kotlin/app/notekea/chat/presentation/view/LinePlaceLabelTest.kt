package app.notekea.chat.presentation.view

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

/** What the card says of a changed line: where it is, and how it is written before and after. */
class LinePlaceLabelTest {
    // The review of 2026-12-28: a box ticked, or a heading made an item, showed two lines alike.
    @Test
    fun `the lines are shown as the note writes them, their marks too`() {
        val ticked = ActionStep(ActionKind.CHANGE_LINE, line = "  - [ ] Anrufen", text = "- [x] Anrufen")
        val reworded = ActionStep(ActionKind.CHANGE_LINE, line = "## Plan", text = "Woche")

        assertEquals(
            listOf("- [ ] Anrufen" to "- [x] Anrufen", "## Plan" to "## Woche"),
            listOf(ticked, reworded).map { linesOf(it) }
        )
    }

    @Test
    fun `the card names where an added text goes in each of its notes`() {
        val week = RelativePath("Reis/Week.md")
        val food = RelativePath("Reis/Eten.md")

        val step = ActionStep(
            ActionKind.APPEND_TEXT,
            listOf(week, food),
            places = mapOf(week to listOf("Taken", "Vrijdag"), food to listOf(""))
        )

        assertEquals("Reis/Week › Taken, Reis/Week › Vrijdag, Reis/Eten", placesOf(step))
    }

    @Test
    fun `the card names the heading of a line its note writes in several parts, and only then`() {
        val step = ActionStep(ActionKind.CHANGE_LINE, line = "- Water")

        assertEquals(
            listOf("Week › Friday", "Week", "Week"),
            listOf("Friday", "", null).map { placeOf("Week", step.copy(section = it)) }
        )
    }
}
