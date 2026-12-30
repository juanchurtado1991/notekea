package app.notekea.feature.cards.domain.study

import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.time.CalendarDate
import app.notekea.feature.cards.domain.format.CardFormat
import app.notekea.feature.cards.domain.making.ProposedCard
import kotlin.test.Test
import kotlin.test.assertEquals

class TwoWayCardsTest {
    private val note = RelativePath("Capitals.md")
    private val first = CalendarDate(2026, 12, 1)
    private val second = CalendarDate(2026, 12, 2)
    private val later = CalendarDate(2026, 12, 14)

    @Test
    fun `a two-way card is read both ways, each side with its part of the schedule`() {
        val text = "#flashcards\nCapital of France:::Paris <!--SR:!2026-12-01,3,250!2026-12-02,4,270-->"

        val cards = CardFormat.cardsOf(note = note, text = text).map {
            listOf(it.question, it.answer, it.due, it.interval, it.ease, it.side)
        }

        assertEquals(
            listOf(
                listOf("Capital of France", "Paris", first, 3, 250, StudyCard.FORWARD),
                listOf("Paris", "Capital of France", second, 4, 270, StudyCard.REVERSE)
            ),
            cards
        )
    }

    @Test
    fun `an answer writes only its side's part, on the line or on the line below`() {
        val inline = "#flashcards\nCapital of France:::Paris <!--SR:!2026-12-01,3,250!2026-12-02,4,270-->"

        val below = "#flashcards\nCapital of France:::Paris\n<!--SR:!2026-12-01,3,250!2026-12-02,4,270-->"

        val written = listOf(answered(inline, StudyCard.REVERSE), answered(below, StudyCard.FORWARD))

        assertEquals(
            listOf(
                "#flashcards\nCapital of France:::Paris <!--SR:!2026-12-01,3,250!2026-12-14,10,290-->",
                "#flashcards\nCapital of France:::Paris\n<!--SR:!2026-12-14,10,290!2026-12-02,4,270-->"
            ),
            written
        )
    }

    @Test
    fun `a new two-way card asks its question first, then its answer gets the second part`() {
        val text = "#flashcards\nCapital of France:::Paris"
        val new = CardFormat.cardsOf(note, text)

        val once = CardFormat.scheduled(text, new.single().copy(due = first, interval = 3, ease = 250))

        val reverse = sideOf(once, StudyCard.REVERSE)

        val twice = CardFormat.scheduled(once, reverse.copy(due = second, interval = 4, ease = 270))

        assertEquals(
            listOf<Any?>(
                listOf(StudyCard.FORWARD),
                true,
                "#flashcards\nCapital of France:::Paris <!--SR:!2026-12-01,3,250!2026-12-02,4,270-->"
            ),
            listOf(new.map { it.side }, reverse.isNew, twice)
        )
    }

    @Test
    fun `a two-way card written anew stays two-way, both its sides new`() {
        val text = "#flashcards\n- Capital of France:::Paris <!--SR:!2026-12-01,3,250!2026-12-02,4,270-->"

        val card = sideOf(text, StudyCard.REVERSE)
        val with = ProposedCard("France's capital?", "Paris", "")

        assertEquals("#flashcards\n- France's capital?:::Paris <!--source: -->", CardFormat.replaced(text, card, with))
    }

    private fun sideOf(text: String, side: Int): StudyCard =
        CardFormat.cardsOf(note = note, text = text).single { it.side == side }

    private fun answered(text: String, side: Int): String = CardFormat.scheduled(
        text,
        sideOf(text = text, side = side).copy(due = later, interval = 10, ease = 290)
    )
}
