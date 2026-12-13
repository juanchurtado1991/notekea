package app.notekea.chat.domain.plan

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Held-out web 5 (batch 17b, 2026-12-12): a note of companion plants written from three pages had a callout of
 * plants to avoid with no link. A line a page backs cites it; a line none backs, a heading or a linked line do not.
 */
class PageCitedTest {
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
}
