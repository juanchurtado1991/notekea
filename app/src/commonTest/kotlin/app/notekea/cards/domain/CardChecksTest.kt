package app.notekea.cards.domain

import app.notekea.core.llm.domain.FakeLlmEngine
import kotlin.test.Test
import kotlin.test.assertEquals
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

    // The held-out suites of 2026-12-10: the 12B wrote the arepas' ingredients as "Arepas (Ingredients)", and every
    // ingredient's card was left out as unnamed.
    @Test
    fun `a subject that adds its line's section is named by the rest, written as asked`() {
        val headings = listOf("Arepas", "Ingredients")
        val subject = "Arepas (Ingredients)"
        val written = "How much warm water is needed for Arepas?"
        val bare = "How much warm water is needed?"
        val named = card(question = "Recipes/Arepas: $written", subject = subject)
        val prefixed = card(question = "Recipes/Arepas: $bare", subject = subject)

        assertEquals(
            expected = listOf(true, false),
            actual = listOf(
                checks.isNamed(card = named, headings = headings, asked = written),
                checks.isNamed(card = prefixed, headings = headings, asked = bare)
            )
        )
    }

    // A fresh batch's 14, batch 18v: the author's card of Deep Work, its subject "Deep Work (book)", was left out.
    @Test
    fun `the note's own name with its kind beside it is named by the note's name alone`() {
        val written = "Who is the author of Deep Work?"
        val asked = "How much is the rent?"
        val book = card(question = "Books/Deep Work: $written", subject = "Deep Work (book)")
        val rent = card(question = "Flats: $asked", subject = "Rent (Delicias 40)")

        assertEquals(
            expected = listOf(true, false),
            actual = listOf(
                checks.isNamed(card = book, headings = listOf("Deep Work"), asked = written),
                checks.isNamed(card = rent, headings = listOf("Flats"), asked = asked)
            )
        )
    }

    // Review of the fix: a section that names the thing itself is not where in the note, but what.
    @Test
    fun `a section heading never stands for the thing an aspect is of`() {
        val rent = card(question = "Flats: How much is the rent?", subject = "Delicias 40 rent")
        val headings = listOf("Flats", "Delicias 40")

        assertFalse(
            actual = checks.isNamed(
                card = rent,
                headings = headings,
                asked = "How much is the rent?"
            )
        )
    }

    @Test
    fun `an answer with a word its sentence does not write is not sourced`() {
        val added = card(answer = "paved out-and-back", sentence = "Cherry Creek path out-and-back")
        assertFalse(actual = checks.isSourced(card = added))
    }

    // The developer's review of 2026-12-02: an open question of the note was a card, its answer the question again.
    @Test
    fun `an answer that says the question again is an echo, whatever its marks`() {
        val echo = card(
            question = "Is one bucket enough, or one per card too?",
            answer = "is one bucket enough or one per card too"
        )

        val answered = card(question = "Is one bucket enough?", answer = "One per merchant")
        assertTrue(actual = checks.isEcho(card = echo))
        assertFalse(actual = checks.isEcho(card = answered))
    }

    // The developer's review of 2026-12-03: six of the 240 cards reviewed answered with the question's own words
    // (a link's name asked and given, a sentence turned round), and none of the six was worth studying.
    @Test
    fun `an answer of the question's own words is an echo, and one that adds a word is not`() {
        val linked = card(
            question = "Home: What is the renovation budget?",
            answer = "Renovation budget"
        )

        val turned = card(
            question = "What is her main evidence for leading the cutover?",
            answer = "Leading the cutover is her main evidence."
        )

        val counted = card(
            question = "How many runs are added per week?",
            answer = "one run per week"
        )

        assertTrue(actual = checks.isEcho(card = linked))
        assertTrue(actual = checks.isEcho(card = turned))
        assertFalse(actual = checks.isEcho(card = counted))
    }

    // The code review of 2026-12-02: any two words sharing five letters were taken as one.
    @Test
    fun `a word that only starts as the sentence's word is another word`() {
        val other = card(answer = "la contraseña", sentence = "El contrato se firma en mayo")
        val longer = card(answer = "international", sentence = "The internal audit is in May")
        assertFalse(actual = checks.isSourced(card = other))
        assertFalse(actual = checks.isSourced(card = longer))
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
