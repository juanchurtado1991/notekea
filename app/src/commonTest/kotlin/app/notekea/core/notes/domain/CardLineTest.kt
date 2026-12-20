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

    // The fourth review of 2026-12-20: a numbered card's question kept `1. `, and writing it again gave
    // `1. 1. Q::A`. The item's marks are read off the question and written back as they were.
    @Test
    fun `a card in any list or quote is read without its marks and written again with them`() {
        val lines = listOf(
            "1. Q::A",
            "1. [ ] Q::A",
            "* Q::A",
            "+ Q::A",
            "> Q::A",
            "> - [x] Q::A",
            "  2) Q::A <!--SR:!2026-12-01,3,250-->"
        )

        assertEquals(
            expected = List(size = lines.size) { CardLine(question = "Q", answer = "A") },
            actual = lines.map { CardLine.of(line = it) }
        )

        assertEquals(
            expected = listOf(
                "1. New::B",
                "1. [ ] New::B",
                "* New::B",
                "+ New::B",
                "> New::B",
                "> - [x] New::B",
                "  2) New::B <!--SR:!2026-12-01,3,250-->"
            ),
            // Read, then written back edited, as the editor does: read again, it is the edited card.
            actual = lines.map { line ->
                CardLine.rewritten(line = line, question = "New", answer = "B").also {
                    assertEquals(
                        expected = CardLine(question = "New", answer = "B"),
                        actual = CardLine.of(line = it)
                    )
                }
            }
        )
    }

    // The fifth review of 2026-12-20: a question that opens with a mark lost it when read back.
    @Test
    fun `a question that opens with a mark is written escaped and reads back whole`() {
        val questions =
            listOf("1. Step one", "2) Two", "- dash", "* star", "+ plus", "> quoted", "> - [x] both")

        val read = questions.flatMap { question ->
            listOf("Q::A", "1. Q::A", "> Q::A").map { line ->
                CardLine.of(
                    line = CardLine.rewritten(line = line, question = question, answer = "B")
                )
            }
        }

        assertEquals(
            expected = questions.flatMap { question ->
                List(size = 3) { CardLine(question = question, answer = "B") }
            },
            actual = read
        )

        assertEquals(
            expected = "1\\. Step one::B",
            actual = CardLine.rewritten(line = "Q::A", question = "1. Step one", answer = "B")
        )
    }
}
