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

    // Neither is a language told by its words: a Japanese or a Dutch text was refused as one that lost sentences.
    @Test
    fun `a translation into a language not told loses no sentence, and a rewrite in the note's own does`() {
        val japanese = "濃いコーヒーを半分、温かい牛乳を半分。リスボンの朝もこんな味がします。"
        val dutch = "Wekelijks boodschappen doen. Morgen bakken tachtig pannenkoeken."
        val shorter = "Wekelijks boodschappen doen."

        assertEquals(
            listOf(emptyList(), emptyList(), listOf("Morgen bakken tachtig pannenkoeken.")),
            listOf(
                KeptSentences.lostIn(japanese, body),
                KeptSentences.lostIn(dutch, body),
                KeptSentences.lostIn(shorter, dutch)
            )
        )
    }
}
