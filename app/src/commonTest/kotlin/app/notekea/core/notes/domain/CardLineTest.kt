package app.notekea.core.notes.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class CardLineTest {
    @Test
    fun `a card written again keeps its place in a list, its source and its schedule`() {
        val kept = "<!--source: The rent.--> <!--SR:!2026-12-01,3,250-->"

        assertEquals(
            expected = "  - Rent now?::700 USD $kept",
            actual = CardLine.rewritten(
                line = "  - Rent?::650 USD $kept",
                question = "Rent now?",
                answer = "700 USD"
            )
        )
    }

    @Test
    fun `a card written again stays one line with one separator`() {
        val line = CardLine.rewritten(line = "Q::A", question = "std::move?", answer = "It\nmoves")

        assertEquals(
            expected = "std:move?::It moves" to CardLine("std:move?", "It moves"),
            actual = line to CardLine.of(line = line)
        )
    }
}
