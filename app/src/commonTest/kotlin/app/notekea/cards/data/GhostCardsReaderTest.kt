package app.notekea.cards.data

import app.notekea.cards.domain.CardKind
import app.notekea.cards.domain.ChosenLines
import kotlin.test.Test
import kotlin.test.assertEquals

/** The model's replies of the cards' making read (4.6): its cards, whole or cut before their end, and its lines. */
class GhostCardsReaderTest {
    private val reader = GhostCardsReader()

    // The code review of 2026-12-02: a reply cut within its room was no cards at all.
    @Test
    fun `a reply cut within a card keeps the cards written whole before it`() {
        val whole = (1..2).joinToString(",") { cardOf(it) }
        val cut = "{\"cards\":[$whole,{\"subject\":\"Lima, on the co"

        assertEquals(
            listOf("Question 1", "Question 2"),
            reader.read(cut)?.map { it.question }
        )
    }

    @Test
    fun `the lines chosen are read with the note's language`() {
        assertEquals(
            ChosenLines(
                "Español",
                listOf(3, 7)
            ),
            reader.chosen("{\"language\":\" Español\",\"lines\":[3,7]}")
        )
    }

    @Test
    fun `the kind of a card is read by the word the model writes, and another word is none`() {
        assertEquals(
            listOf(CardKind.DAY_RECORD, null),
            listOf(
                reader.kind("{\"kind\":\"day_record\"}"),
                reader.kind("{\"kind\":\"a receipt\"}")
            )
        )
    }

    @Test
    fun `a reply that is no JSON at all is none`() {
        assertEquals(
            listOf<Any?>(null, null, null),
            listOf(
                reader.read("I could not make cards."),
                reader.chosen("No line is worth a card."),
                reader.kind("It is a receipt.")
            )
        )
    }

    private fun cardOf(number: Int): String =
        "{\"subject\":\"Peru\",\"question\":\"Question $number\",\"answer\":\"Answer $number\"}"
}
