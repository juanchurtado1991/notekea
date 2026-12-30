package app.notekea.feature.cards.domain.making

import kotlin.test.Test
import kotlin.test.assertTrue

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
