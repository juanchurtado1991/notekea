package app.notekea.core.notes.domain.cards

import kotlin.test.Test
import kotlin.test.assertEquals

class CardLineTest {
    @Test
    fun `a card written again keeps its place in a list, its source and its schedule`() {
        val kept = "<!--source: The rent.--> <!--SR:!2026-12-01,3,250-->"

        assertEquals(
            "  - Rent now?::700 USD $kept",
            CardLine.rewritten(
                "  - Rent?::650 USD $kept",
                "Rent now?",
                "700 USD"
            )
        )
    }

    @Test
    fun `a card written again stays one line with one separator`() {
        val line = CardLine.rewritten("Q::A", "std::move?", "It\nmoves")

        assertEquals("std:move?::It moves" to CardLine("std:move?", "It moves"), line to CardLine.of(line))
    }

    @Test
    fun `a two-way card is read without its third colon and stays two-way when written again`() {
        val line = "- Capital of France:::Paris <!--SR:!2026-12-01,3,250!2026-12-02,4,270-->"

        val rewritten = CardLine.rewritten(
            line,
            "France's capital?",
            "Paris"
        )

        val read = CardLine("Capital of France", "Paris", true)

        assertEquals(
            read to "- France's capital?:::Paris <!--SR:!2026-12-01,3,250!2026-12-02,4,270-->",
            CardLine.of(line = line) to rewritten
        )
    }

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

        assertEquals(List(lines.size) { CardLine("Q", "A") }, lines.map { CardLine.of(it) })

        assertEquals(
            listOf(
                "1. New::B",
                "1. [ ] New::B",
                "* New::B",
                "+ New::B",
                "> New::B",
                "> - [x] New::B",
                "  2) New::B <!--SR:!2026-12-01,3,250-->"
            ),
            lines.map { line ->
                CardLine.rewritten(line = line, question = "New", answer = "B").also {
                    assertEquals(CardLine("New", "B"), CardLine.of(it))
                }
            }
        )
    }

    @Test
    fun `a question that opens with a mark is written escaped and reads back whole`() {
        val questions = listOf("1. Step one", "2) Two", "- dash", "* star", "+ plus", "> quoted", "> - [x] both")

        val read = questions.flatMap { question ->
            listOf("Q::A", "1. Q::A", "> Q::A").map { line ->
                CardLine.of(CardLine.rewritten(line, question, "B"))
            }
        }

        assertEquals(
            questions.flatMap { question ->
                List(3) { CardLine(question, "B") }
            },
            read
        )

        assertEquals("1\\. Step one::B", CardLine.rewritten("Q::A", "1. Step one", "B"))
    }

    @Test
    fun `a stored backslash that escapes no mark reads and saves back as written`() {
        val stored = listOf(
            "\\*Note\\*: x::y",
            "1\\.5 kg::y",
            "\\-5 C::y",
            "\\- not a list::y",
            "\\> x::y",
            "- \\\\- twice::y"
        )

        val read = stored.map { CardLine.of(it)?.question }

        val saved = stored.map { line ->
            val card = CardLine.of(line) ?: error("a card")
            CardLine.rewritten(line, card.question, card.answer)
        }

        assertEquals(listOf("\\*Note\\*: x", "1\\.5 kg", "\\-5 C", "- not a list", "> x", "\\- twice"), read)

        assertEquals(stored, saved)
    }

    @Test
    fun `a question that opens with a box after a marker reads back whole`() {
        val questions = listOf("[1] Smith claims what?", "[x] marks the spot", "[ ] empty")

        val read = questions.flatMap { question ->
            listOf("- Q::A", "1. Q::A", "> - Q::A", "Q::A").map { line ->
                CardLine
                    .of(CardLine.rewritten(line, question, "B"))
                    ?.question
            }
        }

        assertEquals(
            questions.flatMap { question ->
                List(4) { question }
            },
            read
        )

        assertEquals(
            "- \\[1] Smith claims what?::B",
            CardLine.rewritten(
                "- Q::A",
                "[1] Smith claims what?",
                "B"
            )
        )

        assertEquals("[1] Smith::B", CardLine.rewritten("Q::A", "[1] Smith", "B"))
    }

    @Test
    fun `a card after ten thousand backslashes reads without overflowing`() {
        val line = "\\".repeat(n = 10_000) + "- x::A"

        assertEquals("\\".repeat(n = 9_999) + "- x", CardLine.of(line)?.question)
    }

    @Test
    fun `a question that opens with a mark after a marker is saved escaped and reads back the same`() {
        val card = CardLine.of("- - x::A") ?: error("a card")

        val saved = CardLine.rewritten(
            "- - x::A",
            card.question,
            card.answer
        )

        assertEquals(listOf("- x", "- \\- x::A", card), listOf(card.question, saved, CardLine.of(saved)))
    }

    @Test
    fun `an answer keeps its colons, whatever the card's way, and reads back the same`() {
        val answers = listOf("std::vector", ":smile:", "::1")

        val cards = listOf(false, true).flatMap { isTwoWay ->
            answers.map { CardLine("Q", it, isTwoWay) }
        }

        assertEquals<List<CardLine?>>(
            cards,
            cards.map { CardLine.of(CardLine.written(it.question, it.answer, isTwoWay = it.isTwoWay)) }
        )
    }
}
