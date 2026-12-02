package app.notekea.cards.domain

import app.notekea.core.llm.domain.FakeLlmEngine
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** A card names its subject and its answer says only what its sentence or subject says (4.6). */
class CardChecksTest {
    private val checks = CardChecks(llmEngine = FakeLlmEngine())

    @Test
    fun `a question that writes its subject names it, one that leaves it to the note does not`() {
        val named = card(question = "¿Quién es el dueño de Delicias 40?", subject = "Delicias 40")
        val unnamed = card(question = "¿Quién es el dueño?", subject = "Delicias 40")
        assertTrue(actual = checks.isNamed(card = named))
        assertFalse(actual = checks.isNamed(card = unnamed))
    }

    @Test
    fun `a subject of short words only is named by all of them, and no subject names nothing`() {
        val short = card(question = "¿Cuándo nació Ana?", subject = "Ana")
        val none = card(question = "¿Cuándo nació Ana?", subject = "")
        assertTrue(actual = checks.isNamed(card = short))
        assertFalse(actual = checks.isNamed(card = none))
    }

    @Test
    fun `an answer with a word its sentence does not write is not sourced`() {
        val added = card(answer = "paved out-and-back", sentence = "Cherry Creek path out-and-back")
        assertFalse(actual = checks.isSourced(card = added))
    }

    @Test
    fun `an answer from its sentence or subject is sourced, in another form or with its figures`() {
        val copied = card(answer = "Rosa Puig", sentence = "Delicias 40, Arganzuela: Rosa Puig")
        val inflected = card(answer = "entregada", sentence = "Taller de inglés: entregado")
        val figure = card(answer = "1,500 USD", sentence = "El depósito es de 1500 USD")
        val title = card(answer = "Valentina", sentence = "Lo entregó", subject = "Valentina")
        assertTrue(actual = checks.isSourced(card = copied))
        assertTrue(actual = checks.isSourced(card = inflected))
        assertTrue(actual = checks.isSourced(card = figure))
        assertTrue(actual = checks.isSourced(card = title))
    }

    private fun card(
        question: String = "?",
        answer: String = "",
        sentence: String = "",
        subject: String = ""
    ): ProposedCard = ProposedCard(
        question = question,
        answer = answer,
        sentence = sentence,
        subject = subject
    )
}
