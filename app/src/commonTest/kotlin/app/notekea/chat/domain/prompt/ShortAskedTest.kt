package app.notekea.chat.domain.prompt

import kotlin.test.Test
import kotlin.test.assertEquals

/** "solo dime si o no: la cocina ya está terminada?" was answered in 33 words (practice 9, 2026-12-16). */
class ShortAskedTest {
    @Test
    fun `the writer is told the length in the person's own words, and only when they give one`() {
        val told = listOf("auf zehn Wörter", "").map { short ->
            FoundAnswerPrompt
                .answer(
                    task = "Dune auf zehn Wörter",
                    found = listOf("read \"Dune\": one word"),
                    short = short
                )
                .last()
                .text
                .let {
                    "how bare the answer is: \"auf zehn Wörter\"" in it
                }
        }

        assertEquals(
            expected = listOf(true, false),
            actual = told
        )
    }
}
