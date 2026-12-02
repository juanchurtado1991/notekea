package app.notekea.cards.data

import kotlin.test.Test
import kotlin.test.assertEquals

/** The cards read from the model's reply (4.6), whole or cut before its end. */
class GhostCardsReaderTest {
    private val reader = GhostCardsReader()

    // The code review of 2026-12-02: a reply cut within its room was no cards at all.
    @Test
    fun `a reply cut within a card keeps the cards written whole before it`() {
        val whole = (1..2).joinToString(separator = ",") { cardOf(number = it) }
        val cut = "{\"language\":\"English\",\"cards\":[$whole,{\"sentence\":\"Lima lies on the ri"

        assertEquals(
            expected = listOf("Question 1", "Question 2"),
            actual = reader.read(json = cut)?.map { it.question }
        )
    }

    @Test
    fun `a reply that is no JSON at all is none`() {
        assertEquals(
            expected = null,
            actual = reader.read(json = "I could not make cards.")
        )
    }

    private fun cardOf(number: Int): String =
        "{\"sentence\":\"Sentence $number.\",\"subject\":\"Peru\",\"lasting\":\"yes\"," +
            "\"question\":\"Question $number\",\"answer\":\"Answer $number\"}"
}
