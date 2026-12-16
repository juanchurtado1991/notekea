package app.notekea.chat.domain.plan

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Held-out web 5 (batch 17b, 2026-12-12): a note of companion plants written from three pages had a callout of
 * plants to avoid with no link. A line a page backs cites it; a line none backs, a heading or a linked line do not.
 */
class PageCitedTest {
    @Test
    fun `a line whose words are close together on a page cites it, scattered words, properties and code do not`() {
        val filler = List(size = 30) { "jardín huerta riego compost" }.joinToString(separator = " ")

        val page = ReadPage(
            address = "https://www.garvillo.com/es/plantas",
            text = "Plantas acompañantes. No plantar hinojo cerca del pimiento: segrega fenoles. $filler " +
                "El maíz crece alto. $filler Protege la cosecha del viento."
        )

        val text = listOf(
            "---",
            "tags: plantas, pimiento, hinojo, fenoles",
            "---",
            "- Hinojo: segrega fenoles, no plantar cerca del pimiento.",
            "- El maíz alto protege la cosecha.",
            "```",
            "hinojo segrega fenoles pimiento",
            "```"
        ).joinToString(separator = "\n")

        assertEquals(
            expected = listOf(
                "---",
                "tags: plantas, pimiento, hinojo, fenoles",
                "---",
                "- Hinojo: segrega fenoles, no plantar cerca del pimiento. ([garvillo.com](https://www.garvillo.com/es/plantas))",
                "- El maíz alto protege la cosecha.",
                "```",
                "hinojo segrega fenoles pimiento",
                "```"
            ),
            actual = PageCited.of(text = text, pages = listOf(page)).lines()
        )
    }

    @Test
    fun `a line a page backs cites that page, others stay as written`() {
        val pages = listOf(
            ReadPage(
                address = "https://www.garvillo.com/es/plantas",
                text = "Plantas acompañantes. No plantar hinojo cerca del pimiento: segrega fenoles."
            ),
            ReadPage(
                address = "https://kardes.org/pimiento",
                text = "El cebollino ahuyenta pulgones."
            )
        )

        val text = listOf(
            "## Conflictos",
            "- Hinojo: segrega fenoles, no plantar cerca del pimiento.",
            "- La luna llena favorece la siembra de cualquier planta.",
            "- Cebollino: ahuyenta pulgones [site](https://kardes.org/pimiento)"
        ).joinToString(separator = "\n")

        assertEquals(
            expected = listOf(
                "## Conflictos",
                "- Hinojo: segrega fenoles, no plantar cerca del pimiento. ([garvillo.com](https://www.garvillo.com/es/plantas))",
                "- La luna llena favorece la siembra de cualquier planta.",
                "- Cebollino: ahuyenta pulgones [site](https://kardes.org/pimiento)"
            ),
            actual = PageCited.of(text = text, pages = pages).lines()
        )
    }

    // Suite3 web 5 (batch 17w, 2026-12-13): "Pinch… encourage" of a page's "Pinching… encourages" was left uncited.
    @Test
    fun `a line cites the page that writes its words in another form, a short one sharing two does not`() {
        val page = ReadPage(
            address = "https://www.gardeningknowhow.com/basil",
            text = "Pinching the top cluster of leaves on young plants encourages a bushier, more compact plant."
        )

        val text = listOf(
            "- Pinch the top cluster of leaves on young plants to encourage a bushier growth.",
            "- Consider companion planting."
        ).joinToString(separator = "\n")

        assertEquals(
            expected = listOf(
                "- Pinch the top cluster of leaves on young plants to encourage a bushier growth. " +
                    "([gardeningknowhow.com](https://www.gardeningknowhow.com/basil))",
                "- Consider companion planting."
            ),
            actual = PageCited.of(text = text, pages = listOf(page)).lines()
        )
    }

    // Held-out web 5 again (2026-12-15): seventeen plants in a table, and the sites written bare at the end.
    private val kardes = ReadPage(
        address = "https://kardes.org/pimiento",
        text = "Las cebollas alejan gusanos, pulgones y babosas. Las caléndulas repelen insectos y nematodos dañinos."
    )

    private val link = "[kardes.org](https://kardes.org/pimiento)"

    private val table = listOf(
        "| Planta | Beneficio |",
        "| --- | --- |",
        "| Cebollas | Alejan gusanos, pulgones y babosas. |",
        "| Caléndulas | Repelen insectos y nematodos dañinos. |"
    )

    @Test
    fun `a table its pages back links them under it, not in code, nor linked already, nor backed by half`() {
        val own =
            listOf("| Ajo | Lo que sembró la abuela Rosa. |", "| Maíz | Cerca del pozo viejo. |")

        val fenced = listOf("```") + table + "```"
        val sourced = table + listOf("", "Fuente: $link")

        val texts = listOf(
            table + "Riego regular.",
            fenced,
            sourced,
            table + own
        )

        val linked = table + listOf("", link, "", "Riego regular.")

        assertEquals(
            expected = listOf(linked, fenced, sourced, table + own),
            actual = texts.map {
                PageCited.tablesOf(
                    text = it.joinToString(separator = "\n"),
                    pages = listOf(kardes)
                ).lines()
            }
        )
    }

    @Test
    fun `a site written alone is its link, unless two pages of it were read`() {
        val text = "kardes.org\n- kardes.org"
        val other = ReadPage(address = "https://kardes.org/albahaca", text = "La albahaca.")

        assertEquals(
            expected = listOf("$link\n- $link", text),
            actual = listOf(listOf(kardes), listOf(kardes, other)).map {
                PageCited.of(text = text, pages = it)
            }
        )
    }
}
