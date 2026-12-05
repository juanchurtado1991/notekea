package app.notekea.cards.domain

import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The developer's choice of 2026-12-02: the code says which note a card is of. A card's subject unnamed was what
 * failed most in the small models' cards: 175 of 300 of the E2B's, 138 of the E4B's.
 */
class NamedCardTest {
    private val flat = RelativePath(value = "Pisos/Delicias 40.md")

    private fun questionOf(
        question: String,
        answer: String = "01/11/2022",
        note: RelativePath = flat
    ): String = NamedCard
        .of(
            card = ProposedCard(question = question, answer = answer, sentence = ""),
            note = note
        )
        .question

    @Test
    fun `a question that does not write its note's title gets the note's folders and title before it`() {
        assertEquals(
            expected = "Pisos/Delicias 40: ¿Cuándo empezó el contrato?",
            actual = questionOf(question = "¿Cuándo empezó el contrato?")
        )
    }

    @Test
    fun `a question that writes the title, in another form too, is left as it is`() {
        assertEquals(
            expected = listOf("¿Cuándo empezó el contrato de delicias 40?", "Which capital is Lima?"),
            actual = listOf(
                questionOf(question = "¿Cuándo empezó el contrato de delicias 40?"),
                questionOf(
                    question = "Which capital is Lima?",
                    note = RelativePath(value = "Capitals.md")
                )
            )
        )
    }

    @Test
    fun `a question its note's name would answer is left as it is, and so is one left empty`() {
        assertEquals(
            expected = listOf("Who teaches me Japanese?", ""),
            actual = listOf(
                questionOf(
                    question = "Who teaches me Japanese?",
                    answer = "Kenji Mori",
                    note = RelativePath(value = "People/Kenji Mori.md")
                ),
                questionOf(question = "")
            )
        )
    }

    // The drop's probe of PR B: each card of a text's index was named "Huerta Viva/Huerta Viva: …".
    @Test
    fun `a folder's own note is named once`() {
        val card = ProposedCard(question = "¿Cuándo se riega?", answer = "temprano", sentence = "")
        val named = NamedCard.of(card = card, note = RelativePath(value = "Huerta/Huerta.md"))
        assertEquals(expected = "Huerta: ¿Cuándo se riega?", actual = named.question)
    }
}
