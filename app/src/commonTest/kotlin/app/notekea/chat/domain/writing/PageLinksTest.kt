package app.notekea.chat.domain.writing

import kotlin.test.Test
import kotlin.test.assertEquals

/** A note's link to a page the model retyped as `…-a-lisbo.html` (the live web suite, 2026-12-12). */
class PageLinksTest {
    private val flights = "https://www.skyscanner.es/rutas-aereas/mad/lis/madrid-barajas-a-lisboa.html"
    private val train = "https://www.viajeroscallejeros.com/como-ir-de-lisboa-a-sintra/"
    private val next = "https://www.viajeroscallejeros.com/como-ir-de-lisboa-a-sintra/2"

    private val pages = listOf(
        ReadPage(flights, "Vuelos desde 25 €."),
        ReadPage(train, "Tren desde Rossio. Sigue en $next")
    )

    @Test
    fun `an address a letter off a page's is set back to it, its case too`() {
        val texts = listOf(
            "Vuelo a 25 € [fuente](https://www.skyscanner.es/rutas-aereas/mad/lis/madrid-barajas-a-lisbo.html).",
            "Tren: https://www.viajeroscallejeros.com/como-ir-de-lisboa-a-Sintra/"
        )

        assertEquals(
            listOf("Vuelo a 25 € [fuente]($flights).", "Tren: $train"),
            texts.map { PageLinks.kept(it, pages) }
        )
    }

    @Test
    fun `a right address keeps the marks around it, and one a page writes or far from all stays`() {
        val texts = listOf(
            "`$flights` y **$train**, | $flights|",
            "Sigue en $next",
            "Más en https://www.example.org/otra-pagina."
        )

        assertEquals(
            texts,
            texts.map { PageLinks.kept(it, pages) }
        )
    }

    @Test
    fun `a note written from notes alone is kept as it is`() {
        val text = "Ver https://www.skyscanner.es/rutas-aereas/mad/lis/madrid-barajas-a-lisbo.html"

        assertEquals(
            text,
            PageLinks.kept(text, emptyList())
        )
    }

    // Review: an address with brackets of its own, as Wikipedia's, is unwrapped too.
    @Test
    fun `a page's link wrapped as a note's is unwrapped, brackets in its address and all`() {
        val address = "https://es.wikipedia.org/wiki/Ocimum_(planta)"
        val page = ReadPage(address, "Ocimum.")
        val text = "- Albahaca [[es.wikipedia.org]($address)]."
        val expected = "- Albahaca [es.wikipedia.org]($address)."
        val kept = PageLinks.kept(text, listOf(page))
        assertEquals(expected, kept)
    }
}
