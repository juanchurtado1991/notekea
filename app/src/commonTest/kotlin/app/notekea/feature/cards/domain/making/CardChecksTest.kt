package app.notekea.feature.cards.domain.making

import app.notekea.core.llm.domain.FakeLlmEngine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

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
            listOf(checks.isNamed(named, headings, written), checks.isNamed(prefixed, headings, bare))
        )
    }

    @Test
    fun `the note's own name with its kind beside it is named by the note's name alone`() {
        val written = "Who is the author of Deep Work?"
        val asked = "How much is the rent?"
        val book = card("Books/Deep Work: $written", subject = "Deep Work (book)")
        val rent = card("Flats: $asked", subject = "Rent (Delicias 40)")

        assertEquals(
            listOf(true, false),
            listOf(checks.isNamed(book, listOf("Deep Work"), written), checks.isNamed(rent, listOf("Flats"), asked))
        )
    }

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

    @Test
    fun `an answer that says the question again is an echo, whatever its marks`() {
        val echo = card("Is one bucket enough, or one per card too?", "is one bucket enough or one per card too")

        val answered = card("Is one bucket enough?", "One per merchant")
        assertTrue(checks.isEcho(echo))
        assertFalse(checks.isEcho(answered))
    }

    @Test
    fun `an answer of the question's own words is an echo, and one that adds a word is not`() {
        val linked = card("Home: What is the renovation budget?", "Renovation budget")

        val turned = card(
            "What is her main evidence for leading the cutover?",
            "Leading the cutover is her main evidence."
        )

        val counted = card("How many runs are added per week?", "one run per week")

        assertTrue(checks.isEcho(linked))
        assertTrue(checks.isEcho(turned))
        assertFalse(checks.isEcho(counted))
    }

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

    @Test
    fun `an answer in a language that writes no spaces says what its sentence says`() {
        assertTrue(CardWords.writes("骨はカルシウムでできています", "カルシウム"))
        assertFalse(CardWords.writes("骨はカルシウムでできています", "ビタミン"))
    }
}
