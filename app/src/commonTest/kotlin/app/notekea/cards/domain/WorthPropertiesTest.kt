package app.notekea.cards.domain

import kotlin.test.Test
import kotlin.test.assertTrue

/** A note's properties (servings, time, season) are worth cards, unlike Obsidian's own such as tags. */
class WorthPropertiesTest {
    @Test
    fun `a property that says a lasting fact of the note's thing is worth a card like a line`() {
        val instructions = WorthPrompt
            .messages("Books/Atlas", "[1] pages: 320", null)
            .first()
            .text

        val rule = "is a line like any other when it says such a fact of what the note is about"
        assertTrue(rule in instructions)
    }
}
