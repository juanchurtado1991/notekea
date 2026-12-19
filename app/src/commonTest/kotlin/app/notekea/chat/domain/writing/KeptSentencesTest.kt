package app.notekea.chat.domain.writing

import kotlin.test.Test
import kotlin.test.assertEquals

/** A rewrite keeps every sentence of the note, in other words or marks: held-out 16 lost its Lisbon line. */
class KeptSentencesTest {
    private val body = "Half strong coffee, half hot milk. Mornings in Lisbon taste like this too."

    @Test
    fun `a sentence the rewrite left out is lost, one written in other marks is kept`() {
        val recipe = "# Café con leche\n\n### Ingredients\n* 1/2 strong coffee\n* 1/2 hot milk"
        val whole = "$recipe\n\nMornings in Lisbon taste like this too."

        assertEquals(
            expected = listOf(listOf("Mornings in Lisbon taste like this too."), emptyList()),
            actual = listOf(
                KeptSentences.lostIn(written = recipe, body = body),
                KeptSentences.lostIn(written = whole, body = body)
            )
        )
    }

    @Test
    fun `a heading of one word and a page number are no sentence a rewrite must keep`() {
        val contract = "## Page 2\n\nThe client pays through the site within thirty days."
        val tidied = "## Payment\n\nThe client pays through the site within thirty days."

        assertEquals(
            expected = emptyList(),
            actual = KeptSentences.lostIn(written = tidied, body = contract)
        )
    }
}
