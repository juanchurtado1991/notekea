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

    // The code review of 2026-12-11: `Q:::A`, a two-way card, asked `Q` with the answer `:A`; written again in the
    // editor it became a one-way card.
    @Test
    fun `a two-way card is read without its third colon and stays two-way when written again`() {
        val line = "- Capital of France:::Paris <!--SR:!2026-12-01,3,250!2026-12-02,4,270-->"

        val rewritten = CardLine.rewritten(
            line = line,
            question = "France's capital?",
            answer = "Paris"
        )

        val read = CardLine(question = "Capital of France", answer = "Paris", isTwoWay = true)

        assertEquals(
            expected = read to "- France's capital?:::Paris <!--SR:!2026-12-01,3,250!2026-12-02,4,270-->",
            actual = CardLine.of(line = line) to rewritten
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

    // The sixth review of 2026-12-20: a backslash that escaped no mark was dropped when read and lost when saved.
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

        val read = stored.map { CardLine.of(line = it)?.question }

        val saved = stored.map { line ->
            val card = CardLine.of(line = line) ?: error("a card")
            CardLine.rewritten(line = line, question = card.question, answer = card.answer)
        }

        assertEquals(
            expected = listOf("\\*Note\\*: x", "1\\.5 kg", "\\-5 C", "- not a list", "> x", "\\- twice"),
            actual = read
        )

        assertEquals(expected = stored, actual = saved)
    }

    // The sixth review of 2026-12-20: a question that opens with a box, after a list's marker, was read as a task.
    @Test
    fun `a question that opens with a box after a marker reads back whole`() {
        val questions = listOf("[1] Smith claims what?", "[x] marks the spot", "[ ] empty")

        val read = questions.flatMap { question ->
            listOf("- Q::A", "1. Q::A", "> - Q::A", "Q::A").map { line ->
                CardLine.of(
                    line = CardLine.rewritten(line = line, question = question, answer = "B")
                )?.question
            }
        }

        assertEquals(
            expected = questions.flatMap { question ->
                List(size = 4) { question }
            },
            actual = read
        )

        assertEquals(
            expected = "- \\[1] Smith claims what?::B",
            actual = CardLine.rewritten(
                line = "- Q::A",
                question = "[1] Smith claims what?",
                answer = "B"
            )
        )

        assertEquals(
            expected = "[1] Smith::B",
            actual = CardLine.rewritten(line = "Q::A", question = "[1] Smith", answer = "B")
        )
    }

    // The seventh review of 2026-12-20: reading a card after a long run of backslashes overflowed the stack.
    @Test
    fun `a card after ten thousand backslashes reads without overflowing`() {
        val line = "\\".repeat(n = 10_000) + "- x::A"

        assertEquals(
            expected = "\\".repeat(n = 9_999) + "- x",
            actual = CardLine.of(line = line)?.question
        )
    }

    // The seventh review of 2026-12-20: a question that opens with a mark after the line's own is saved as CommonMark
    // writes it, escaped, not byte for byte as stored; read again it is the same card.
    @Test
    fun `a question that opens with a mark after a marker is saved escaped and reads back the same`() {
        val card = CardLine.of(line = "- - x::A") ?: error("a card")

        val saved = CardLine.rewritten(
            line = "- - x::A",
            question = card.question,
            answer = card.answer
        )

        assertEquals(
            expected = listOf("- x", "- \\- x::A", card),
            actual = listOf(card.question, saved, CardLine.of(line = saved))
        )
    }
}
