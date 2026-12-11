package app.notekea.cards.domain

import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

/** What a note keeps when its cards are read and written: its line breaks, its code, and which card is which. */
class CardFormatNoteTest {
    private val note = RelativePath(value = "Capitals.md")
    private val due = CalendarDate(year = 2026, month = 12, day = 14)

    // The code review of 2026-12-11: an answer or a rewrite turned every `\r\n` of the note into `\n`.
    @Test
    fun `a note with CRLF line breaks keeps them when a card is answered or written anew`() {
        val text = "#flashcards\r\nA::1\r\n<!--SR:!2026-11-20,3,250-->\r\nB::2\r\n"
        val cards = CardFormat.cardsOf(note = note, text = text)
        val answered = cards[0].copy(due = due, interval = 7)
        val scheduled = CardFormat.scheduled(text = text, card = answered)
        val with = ProposedCard(question = "C", answer = "3", sentence = "")

        assertEquals(
            expected = listOf(
                listOf("A" to "1", "B" to "2"),
                "#flashcards\r\nA::1\r\n<!--SR:!2026-12-14,7,250-->\r\nB::2\r\n",
                "#flashcards\r\nC::3 <!--source: -->\r\nB::2\r\n"
            ),
            actual = listOf(
                cards.map {
                    it.question to it.answer
                },
                scheduled,
                CardFormat.replaced(
                    text = text,
                    card = cards[0],
                    with = with
                )
            )
        )
    }

    // The code review of 2026-12-11: only backtick fences were code, so `std::vector` in a `~~~` block was a card.
    @Test
    fun `a line in a tilde fence is code, not a card`() {
        val text = "#flashcards\n~~~cpp\nstd::vector<int> v;\n~~~\nCapital of Peru::Lima"

        assertEquals(
            expected = listOf("Capital of Peru"),
            actual = CardFormat.cardsOf(note = note, text = text).map { it.question }
        )
    }

    // The code review of 2026-12-11: a card no longer on its line was found by its question alone, so another card
    // asking the same got its schedule.
    @Test
    fun `a card that moved is found by its question and answer, not by a card asking the same`() {
        val text = "#flashcards\nCapital?::Paris\nCapital?::Madrid"
        val madrid = CardFormat.cardsOf(note = note, text = text).single { it.answer == "Madrid" }
        val moved = "#flashcards\nA new first line\nCapital?::Paris\nCapital?::Madrid"
        val found = CardFormat.located(text = moved, card = madrid)

        assertEquals(
            expected = listOf<Any?>(3, "Madrid"),
            actual = listOf(found?.line, found?.answer)
        )
    }
}
