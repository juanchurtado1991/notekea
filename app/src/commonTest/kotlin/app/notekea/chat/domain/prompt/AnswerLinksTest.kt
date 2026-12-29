package app.notekea.chat.domain.prompt

import kotlin.test.Test
import kotlin.test.assertEquals

/** An answer links only where the turn has been, never to a made-up address. */
class AnswerLinksTest {
    @Test
    fun `a link to a site the turn never saw is taken out, and a page read keeps its link`() {
        val known = "read \"Greenhouse\": status active\nread \"Budget 2026\": total 9,600 USD\n" +
            "fetch https://en.wikipedia.org/wiki/Lisbon: 545,000"

        assertEquals(
            listOf(
                "The status is **active**.",
                "The total is **9,600 USD**, in Budget 2026.",
                "Rosa's phone is **8855-2310**.",
                "Lisbon has 545,000 people [Wikipedia](https://en.wikipedia.org/wiki/Lisbon)."
            ),
            listOf(
                "The status is **active** [site](https://example.com/greenhouse).",
                "The total is **9,600 USD**, in [Budget 2026](https://example.com/budget-2026).",
                "Rosa's phone is **8855-2310** [read \"Rosa Quesada\"](https://example.com/notes/Rosa%20Quesada).",
                "Lisbon has 545,000 people [Wikipedia](https://en.wikipedia.org/wiki/Lisbon)."
            ).map { AnswerLinks.kept(it, known) }
        )
    }

    // Case 3.3-10 (2026-12-28): a note's path written as an address, spaces and all, was no link to look at.
    @Test
    fun `a note's path written as a web address is its name alone, and a link within the vault stays`() {
        assertEquals(
            "Ci sono Recipes/Pasta e fagioli e [Dune](Books/My Dune.md).",
            AnswerLinks.kept(
                "Ci sono [Recipes/Pasta e fagioli](https://Recipes/Pasta e fagioli) e [Dune](Books/My Dune.md).",
                "Recipes: 1 note (Pasta e fagioli)"
            )
        )
    }

    // Step 9 of the review of 2026-12-19: no list of empty words, in two languages, says which words of a made-up
    // link go; those the turn never saw go with it, in any language, and those it read stay.
    @Test
    fun `a made-up link's words stay only when the turn has seen them`() {
        val known = "read \"Arepas\": corn flour and salt"

        assertEquals(
            listOf("Corn flour, from Arepas.", "Corn flour."),
            listOf(
                "Corn flour, from [Arepas](https://example.com/arepas).",
                "Corn flour [Quelle](https://example.com/arepas)."
            ).map { AnswerLinks.kept(it, known) }
        )
    }

    // The code review of 2026-11-22: the site was cut only at `/`, so a page read at an address
    // with a query and no path was a site of its own, and the links to it were taken out.
    @Test
    fun `a link to a site the turn read stays, however that address ended or was written`() {
        val answer = "It grows 2.3 million tonnes [FAO](https://www.fao.org/data)."

        assertEquals(
            answer,
            AnswerLinks.kept(
                answer,
                "fetch https://FAO.org?lang=en: 2.3 million tonnes"
            )
        )
    }

    // The first batch's web 4 (2026-12-15): "09:30-17:30 [https://…/hours]" could not be opened.
    @Test
    fun `an address in brackets alone is made a link, and a whole link stays as it is`() {
        val answers = listOf(
            "Open 09:30 [https://abbey.pt/hours].",
            "Open 09:30 [https://abbey.pt/hours](https://abbey.pt/hours)."
        )

        assertEquals(
            listOf("Open 09:30 [abbey.pt](https://abbey.pt/hours).", answers.last()),
            answers.map {
                AnswerLinks.kept(it, "fetch https://abbey.pt/hours: 09:30")
            }
        )
    }

    // Review 2026-12-11: every "[ ]" and "()" of an answer went, a task's box and a call's brackets too.
    @Test
    fun `only the brackets a dropped link left behind go, a task's box and a call's stay`() {
        assertEquals(
            listOf(
                "- [ ] Buy milk\n- [ ] Call `save()`",
                "The status is active."
            ),
            listOf(
                "- [ ] Buy milk\n- [ ] Call `save()`",
                "The status is active ([site](https://example.com/greenhouse))."
            ).map { AnswerLinks.kept(it, "") }
        )
    }

    @Test
    fun `an answer from the notes alone is not asked for links, and one from a page is`() {
        val asked = listOf(
            "read \"Greenhouse\": status active",
            "fetch https://en.wikipedia.org/wiki/Lisbon: 545,000"
        ).map { found ->
            FoundAnswerPrompt.answer("what is it?", listOf(found)).first().text
        }

        assertEquals(
            listOf(false, true, true, false),
            listOf(
                "[site](https://…)" in asked[0],
                "never as a link: no web page was read" in asked[0],
                "[site](https://…)" in asked[1],
                "never as a link" in asked[1]
            )
        )
    }
}
