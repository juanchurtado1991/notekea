package app.notekea.feature.chat.domain.prompt

import kotlin.test.Test
import kotlin.test.assertEquals

class ShortAskedTest {
    @Test
    fun `the writer is told the length in the person's own words, and only when they give one`() {
        val told = listOf("auf zehn Wörter", "").map { short ->
            FoundAnswerPrompt
                .answer(
                    task = "Dune auf zehn Wörter",
                    found = listOf("read \"Dune\": one word"),
                    short = short
                ).last()
                .text
                .let {
                    "how bare the answer is: \"auf zehn Wörter\"" in it
                }
        }

        assertEquals(listOf(true, false), told)
    }
}
