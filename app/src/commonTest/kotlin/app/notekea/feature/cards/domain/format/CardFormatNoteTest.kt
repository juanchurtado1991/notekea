package app.notekea.feature.cards.domain.format

import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.time.CalendarDate
import app.notekea.feature.cards.domain.making.ProposedCard
import kotlin.test.Test
import kotlin.test.assertEquals

class CardFormatNoteTest {
    private val note = RelativePath("Capitals.md")
    private val due = CalendarDate(2026, 12, 14)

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

    @Test
    fun `a card that moved is found by its question and answer, not by a card asking the same`() {
        val text = "#flashcards\nCapital?::Paris\nCapital?::Madrid"
        val madrid = CardFormat.cardsOf(note = note, text = text).single { it.answer == "Madrid" }
        val moved = "#flashcards\nA new first line\nCapital?::Paris\nCapital?::Madrid"
        val found = CardFormat.located(moved, madrid)

        assertEquals(listOf<Any?>(3, "Madrid"), listOf(found?.line, found?.answer))
    }
}
