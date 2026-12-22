package app.notekea.cards.domain

import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The developer's choice of 2026-12-02: the code says which note a card is of. A card's subject unnamed was what
 * failed most in the small models' cards: 175 of 300 of the E2B's, 138 of the E4B's.
 */
class NamedCardTest {
    private val flat = RelativePath("Pisos/Delicias 40.md")

    private fun questionOf(
        question: String,
        answer: String = "01/11/2022",
        note: RelativePath = flat
    ): String = NamedCard
        .of(
            ProposedCard(question, answer, ""),
            note
        ).question

    @Test
    fun `a question that does not write its note's title gets the note's folders and title before it`() {
        assertEquals(
            "Pisos/Delicias 40: ¿Cuándo empezó el contrato?",
            questionOf("¿Cuándo empezó el contrato?")
        )
    }

    @Test
    fun `a question that writes the title, in another form too, is left as it is`() {
        assertEquals(
            listOf("¿Cuándo empezó el contrato de delicias 40?", "Which capital is Lima?"),
            listOf(
                questionOf("¿Cuándo empezó el contrato de delicias 40?"),
                questionOf(
                    "Which capital is Lima?",
                    note = RelativePath("Capitals.md")
                )
            )
        )
    }

    @Test
    fun `a question its note's name would answer is left as it is, and so is one left empty`() {
        assertEquals(
            listOf("Who teaches me Japanese?", ""),
            listOf(
                questionOf(
                    "Who teaches me Japanese?",
                    "Kenji Mori",
                    RelativePath("People/Kenji Mori.md")
                ),
                questionOf("")
            )
        )
    }

    // The drop's probe of PR B: each card of a text's index was named "Huerta Viva/Huerta Viva: …".
    @Test
    fun `a folder's own note is named once`() {
        val card = ProposedCard("¿Cuándo se riega?", "temprano", "")
        val named = NamedCard.of(card, RelativePath("Huerta/Huerta.md"))
        assertEquals("Huerta: ¿Cuándo se riega?", named.question)
    }
}
