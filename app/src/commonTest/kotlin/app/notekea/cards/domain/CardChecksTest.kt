package app.notekea.cards.domain

import app.notekea.core.llm.domain.FakeLlmEngine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** A card names its subject and its answer says only what its sentence or subject says. */
class CardChecksTest {
    private val checks = CardChecks(FakeLlmEngine())

    @Test
    fun `a question that writes its subject names it, one that leaves it to the note does not`() {
        val named = card("¿Quién es el dueño de Delicias 40?", subject = "Delicias 40")
        val unnamed = card("¿Quién es el dueño?", subject = "Delicias 40")
        assertTrue(checks.isNamed(named))
        assertFalse(checks.isNamed(unnamed))
    }

    @Test
    fun `a subject of short words only is named by all of them, and no subject names nothing`() {
        val short = card("¿Cuándo nació Ana?", subject = "Ana")
        val none = card("¿Cuándo nació Ana?", subject = "")
        assertTrue(checks.isNamed(short))
        assertFalse(checks.isNamed(none))
    }

    // The held-out suites of 2026-12-10: the 12B wrote the arepas' ingredients as "Arepas (Ingredients)", and every
    // ingredient's card was left out as unnamed.
    @Test
    fun `a subject that adds its line's section is named by the rest, written as asked`() {
        val headings = listOf("Arepas", "Ingredients")
        val subject = "Arepas (Ingredients)"
        val written = "How much warm water is needed for Arepas?"
        val bare = "How much warm water is needed?"
        val named = card("Recipes/Arepas: $written", subject = subject)
        val prefixed = card("Recipes/Arepas: $bare", subject = subject)

        assertEquals(
            listOf(true, false),
            listOf(
                checks.isNamed(named, headings, written),
                checks.isNamed(prefixed, headings, bare)
            )
        )
    }

    // A fresh batch's 14, batch 18v: the author's card of Deep Work, its subject "Deep Work (book)", was left out.
    @Test
    fun `the note's own name with its kind beside it is named by the note's name alone`() {
        val written = "Who is the author of Deep Work?"
        val asked = "How much is the rent?"
        val book = card("Books/Deep Work: $written", subject = "Deep Work (book)")
        val rent = card("Flats: $asked", subject = "Rent (Delicias 40)")

        assertEquals(
            listOf(true, false),
            listOf(
                checks.isNamed(book, listOf("Deep Work"), written),
                checks.isNamed(rent, listOf("Flats"), asked)
            )
        )
    }

    // Review of the fix: a section that names the thing itself is not where in the note, but what.
    @Test
    fun `a section heading never stands for the thing an aspect is of`() {
        val rent = card("Flats: How much is the rent?", subject = "Delicias 40 rent")
        val headings = listOf("Flats", "Delicias 40")

        assertFalse(
            checks.isNamed(
                rent,
                headings,
                "How much is the rent?"
            )
        )
    }

    @Test
    fun `an answer with a word its sentence does not write is not sourced`() {
        val added = card(answer = "paved out-and-back", sentence = "Cherry Creek path out-and-back")
        assertFalse(checks.isSourced(added))
    }

    // The developer's review of 2026-12-02: an open question of the note was a card, its answer the question again.
    @Test
    fun `an answer that says the question again is an echo, whatever its marks`() {
        val echo = card(
            "Is one bucket enough, or one per card too?",
            "is one bucket enough or one per card too"
        )

        val answered = card("Is one bucket enough?", "One per merchant")
        assertTrue(checks.isEcho(echo))
        assertFalse(checks.isEcho(answered))
    }

    // The developer's review of 2026-12-03: six of the 240 cards reviewed answered with the question's own words
    // (a link's name asked and given, a sentence turned round), and none of the six was worth studying.
    @Test
    fun `an answer of the question's own words is an echo, and one that adds a word is not`() {
        val linked = card(
            "Home: What is the renovation budget?",
            "Renovation budget"
        )

        val turned = card(
            "What is her main evidence for leading the cutover?",
            "Leading the cutover is her main evidence."
        )

        val counted = card(
            "How many runs are added per week?",
            "one run per week"
        )

        assertTrue(checks.isEcho(linked))
        assertTrue(checks.isEcho(turned))
        assertFalse(checks.isEcho(counted))
    }

    // The code review of 2026-12-02: any two words sharing five letters were taken as one.
    @Test
    fun `a word that only starts as the sentence's word is another word`() {
        val other = card(answer = "la contraseña", sentence = "El contrato se firma en mayo")
        val longer = card(answer = "international", sentence = "The internal audit is in May")
        assertFalse(checks.isSourced(other))
        assertFalse(checks.isSourced(longer))
    }

    @Test
    fun `an answer from its sentence or subject is sourced, in another form or with its figures`() {
        val copied = card(answer = "Rosa Puig", sentence = "Delicias 40, Arganzuela: Rosa Puig")
        val inflected = card(answer = "entregada", sentence = "Taller de inglés: entregado")
        val figure = card(answer = "1,500 USD", sentence = "El depósito es de 1500 USD")
        val title = card(answer = "Valentina", sentence = "Lo entregó", subject = "Valentina")
        assertTrue(checks.isSourced(copied))
        assertTrue(checks.isSourced(inflected))
        assertTrue(checks.isSourced(figure))
        assertTrue(checks.isSourced(title))
    }

    private fun card(
        question: String = "?",
        answer: String = "",
        sentence: String = "",
        subject: String = ""
    ): ProposedCard = ProposedCard(
        question,
        answer,
        sentence,
        subject
    )

    // Japanese writes no spaces: the sentence was one word, and no term of it was ever found in it.
    @Test
    fun `an answer in a language that writes no spaces says what its sentence says`() {
        assertTrue(CardWords.writes("骨はカルシウムでできています", "カルシウム"))
        assertFalse(CardWords.writes("骨はカルシウムでできています", "ビタミン"))
    }
}
