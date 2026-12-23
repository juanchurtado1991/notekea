package app.notekea.chat.domain.writing

import kotlin.test.Test
import kotlin.test.assertEquals

/** A rewrite keeps every sentence of the note, in other words or marks. */
class KeptSentencesTest {
    private val body = "Half strong coffee, half hot milk. Mornings in Lisbon taste like this too."

    @Test
    fun `a sentence the rewrite left out is lost, one written in other marks is kept`() {
        val recipe = "# Café con leche\n\n### Ingredients\n* 1/2 strong coffee\n* 1/2 hot milk"
        val whole = "$recipe\n\nMornings in Lisbon taste like this too."

        assertEquals(
            listOf(listOf("Mornings in Lisbon taste like this too."), emptyList()),
            listOf(
                KeptSentences.lostIn(recipe, body),
                KeptSentences.lostIn(whole, body)
            )
        )
    }

    @Test
    fun `a heading of one word and a page number are no sentence a rewrite must keep`() {
        val contract = "## Page 2\n\nThe client pays through the site within thirty days."
        val tidied = "## Payment\n\nThe client pays through the site within thirty days."

        assertEquals(
            emptyList(),
            KeptSentences.lostIn(tidied, contract)
        )
    }

    @Test
    fun `a sentence left out is lost in any language, also when few words of the note are left`() {
        val dutch = "Wekelijks boodschappen doen. Morgen bakken tachtig pannenkoeken."
        val shorter = "Wekelijks boodschappen doen."

        assertEquals(
            listOf(
                listOf("Morgen bakken tachtig pannenkoeken."),
                listOf("Half strong coffee, half hot milk.", "Mornings in Lisbon taste like this too.")
            ),
            listOf(
                KeptSentences.lostIn(shorter, dutch),
                KeptSentences.lostIn("Breakfast ideas", body)
            )
        )
    }
}
