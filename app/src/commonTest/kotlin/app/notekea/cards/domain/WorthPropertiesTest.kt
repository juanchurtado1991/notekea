package app.notekea.cards.domain

import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Suite3 15 and 16 (batch 17g, 2026-12-12): the cards of a recipe and a garden plan left out its servings, its time
 * and its season, written as properties at the note's top, as if they were the note's own data, as its tags are.
 */
class WorthPropertiesTest {
    @Test
    fun `a property that says a lasting fact of the note's thing is worth a card like a line`() {
        val instructions = WorthPrompt
            .messages(title = "Books/Atlas", text = "[1] pages: 320", place = null)
            .first()
            .text

        val rule = "is a line like any other when it says such a fact of what the note is about"
        assertTrue(actual = rule in instructions)
    }
}
