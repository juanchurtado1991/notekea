package app.notekea.cards.domain

import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

/** What a note keeps when its cards are read and written: its line breaks, and which card is which. */
class CardFormatNoteTest {
    private val note = RelativePath("Capitals.md")
    private val due = CalendarDate(2026, 12, 14)

    // The code review of 2026-12-11: an answer or a rewrite turned every `\r\n` of the note into `\n`.
    @Test
    fun `a note with CRLF line breaks keeps them when a card is answered or written anew`() {
        val text = "#flashcards\r\nA::1\r\n<!--SR:!2026-11-20,3,250-->\r\nB::2\r\n"
        val cards = CardFormat.cardsOf(note, text)
        val answered = cards[0].copy(due = due, interval = 7)
        val scheduled = CardFormat.scheduled(text, answered)
        val with = ProposedCard("C", "3", "")

        assertEquals(
            listOf(
                listOf("A" to "1", "B" to "2"),
                "#flashcards\r\nA::1\r\n<!--SR:!2026-12-14,7,250-->\r\nB::2\r\n",
                "#flashcards\r\nC::3 <!--source: -->\r\nB::2\r\n"
            ),
            listOf(
                cards.map {
                    it.question to it.answer
                },
                scheduled,
                CardFormat.replaced(
                    text,
                    cards[0],
                    with
                )
            )
        )
    }

    // The code review of 2026-12-11: a card no longer on its line was found by its question alone, so another card
    // asking the same got its schedule.
    @Test
    fun `a card that moved is found by its question and answer, not by a card asking the same`() {
        val text = "#flashcards\nCapital?::Paris\nCapital?::Madrid"
        val madrid = CardFormat.cardsOf(note = note, text = text).single { it.answer == "Madrid" }
        val moved = "#flashcards\nA new first line\nCapital?::Paris\nCapital?::Madrid"
        val found = CardFormat.located(moved, madrid)

        assertEquals(
            listOf<Any?>(3, "Madrid"),
            listOf(found?.line, found?.answer)
        )
    }
}
