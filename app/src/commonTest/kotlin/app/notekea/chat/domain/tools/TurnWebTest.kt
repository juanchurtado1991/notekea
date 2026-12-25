package app.notekea.chat.domain.tools

import app.notekea.chat.domain.writing.ReadPage
import kotlin.test.Test
import kotlin.test.assertEquals

/** The pages a turn may cite: the model writes their marks, the code their links. */
class TurnWebTest {
    private val basil = "https://basil.example.org/blooms"
    private val herbs = "https://www.herbs.example.net/pinch"

    @Test
    fun `the last answer's pages are numbered first, then each page read, once each`() {
        val web = TurnWeb(lastAnswer = "Cut the blooms ([basil.example.org]($basil)).")
        web.keep(ReadPage(herbs, "Pinch."))
        web.keep(ReadPage(basil, "Blooms."))

        assertEquals(
            listOf(
                listOf("[@1]", "[@2]"),
                "- Cut them [basil.example.org]($basil).\n- Pinch them [herbs.example.net]($herbs)\n- Water."
            ),
            listOf(
                listOf(basil, herbs).map { web.markOf(it) },
                web.linked("- Cut them [@1].\n- Pinch them [@2]\n- Water [@3].")
            )
        )
    }

    @Test
    fun `the last answer is read with numbers for links, its words kept and its addresses under it`() {
        val answer = "Cut the blooms ([basil.example.org]($basil)). See [how to pinch]($herbs)."

        assertEquals(
            "Cut the blooms ([@1]). See how to pinch [@2].\nPages it links: [@1] $basil, [@2] $herbs",
            TurnWeb(lastAnswer = answer).withNumbers(answer)
        )
    }

    @Test
    fun `the marks a note's own line has stay to the letter, and the others of the new line are links`() {
        val web = TurnWeb(lastAnswer = "([a.example.org]($basil)) ([b.example.org]($herbs))")
        val line = "Boil[@1] for 3 min ^tip [@1]"

        assertEquals(
            listOf("Boil[@1] for 5 min ^tip [@1]", "Boil[@1] for 5 min [@1] [herbs.example.net]($herbs) ^tip"),
            listOf("Boil[@1] for 5 min ^tip [@1]", "Boil[@1] for 5 min ^tip [@1] [@2]").map { web.linked(it, line) }
        )
    }

    @Test
    fun `an address cites a page only when the turn was given it, not when the model's own call wrote it`() {
        val web = TurnWeb()
        web.see("The person's: `https://ana.example.org/a`. Found: https://b.example.org/b")
        web.see("fetch \"https://made.example.org/up\": not allowed.", "https://made.example.org/up")

        val cited = listOf(
            "Cut them [here](https://ana.example.org/a#top).",
            "Cut them https://b.example.org/b/",
            "Cut them [here](https://made.example.org/up)."
        ).map { web.isCited(it) }

        assertEquals(listOf(true, true, false), cited)
    }

    @Test
    fun `numbers, note links and footnotes of the person's are left as written`() {
        val text = "See figure [1], [[12]], [text][1] and `arr[1]`.\n\n[1]: https://a.example.org\n[^2]: Mine."

        val webs = listOf(TurnWeb(lastAnswer = text), TurnWeb(lastAnswer = "([a.example.org]($basil))"))
        assertEquals(List(2) { text }, webs.map { it.linked(text) })
        assertEquals(text, webs.first().withNumbers(text))
    }
}
