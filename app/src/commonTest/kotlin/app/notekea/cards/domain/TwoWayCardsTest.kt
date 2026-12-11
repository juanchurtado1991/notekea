package app.notekea.cards.domain

import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Two-way cards (`Question:::Answer`) as Obsidian's Spaced Repetition plugin writes them: a card per side, each with
 * its part of the schedule. The code review of 2026-12-11: the answer was read as `:Paris`, the two-part schedule was
 * not read, and an answer added a second comment that broke the card for the plugin.
 */
class TwoWayCardsTest {
    private val note = RelativePath(value = "Capitals.md")
    private val first = CalendarDate(year = 2026, month = 12, day = 1)
    private val second = CalendarDate(year = 2026, month = 12, day = 2)
    private val later = CalendarDate(year = 2026, month = 12, day = 14)

    @Test
    fun `a two-way card is read both ways, each side with its part of the schedule`() {
        val text =
            "#flashcards\nCapital of France:::Paris <!--SR:!2026-12-01,3,250!2026-12-02,4,270-->"

        val cards = CardFormat.cardsOf(note = note, text = text).map {
            listOf(it.question, it.answer, it.due, it.interval, it.ease, it.side)
        }

        assertEquals(
            expected = listOf(
                listOf("Capital of France", "Paris", first, 3, 250, StudyCard.FORWARD),
                listOf("Paris", "Capital of France", second, 4, 270, StudyCard.REVERSE)
            ),
            actual = cards
        )
    }

    @Test
    fun `an answer writes only its side's part, on the line or on the line below`() {
        val inline =
            "#flashcards\nCapital of France:::Paris <!--SR:!2026-12-01,3,250!2026-12-02,4,270-->"

        val below =
            "#flashcards\nCapital of France:::Paris\n<!--SR:!2026-12-01,3,250!2026-12-02,4,270-->"

        val written = listOf(
            answered(text = inline, side = StudyCard.REVERSE),
            answered(text = below, side = StudyCard.FORWARD)
        )

        assertEquals(
            expected = listOf(
                "#flashcards\nCapital of France:::Paris <!--SR:!2026-12-01,3,250!2026-12-14,10,290-->",
                "#flashcards\nCapital of France:::Paris\n<!--SR:!2026-12-14,10,290!2026-12-02,4,270-->"
            ),
            actual = written
        )
    }

    // The plugin reads the parts in the sides' order, so the reverse side comes once the forward one has its part.
    @Test
    fun `a new two-way card asks its question first, then its answer gets the second part`() {
        val text = "#flashcards\nCapital of France:::Paris"
        val new = CardFormat.cardsOf(note = note, text = text)

        val once = CardFormat.scheduled(
            text = text,
            card = new.single().copy(due = first, interval = 3, ease = 250)
        )

        val reverse = sideOf(text = once, side = StudyCard.REVERSE)

        val twice = CardFormat.scheduled(
            text = once,
            card = reverse.copy(due = second, interval = 4, ease = 270)
        )

        assertEquals(
            expected = listOf<Any?>(
                listOf(StudyCard.FORWARD),
                true,
                "#flashcards\nCapital of France:::Paris <!--SR:!2026-12-01,3,250!2026-12-02,4,270-->"
            ),
            actual = listOf(new.map { it.side }, reverse.isNew, twice)
        )
    }

    @Test
    fun `a two-way card written anew stays two-way, both its sides new`() {
        val text =
            "#flashcards\n- Capital of France:::Paris <!--SR:!2026-12-01,3,250!2026-12-02,4,270-->"

        val card = sideOf(text = text, side = StudyCard.REVERSE)
        val with = ProposedCard(question = "France's capital?", answer = "Paris", sentence = "")

        assertEquals(
            expected = "#flashcards\n- France's capital?:::Paris <!--source: -->",
            actual = CardFormat.replaced(text = text, card = card, with = with)
        )
    }

    private fun sideOf(text: String, side: Int): StudyCard =
        CardFormat.cardsOf(note = note, text = text).single { it.side == side }

    private fun answered(text: String, side: Int): String = CardFormat.scheduled(
        text = text,
        card = sideOf(text = text, side = side).copy(due = later, interval = 10, ease = 290)
    )
}
