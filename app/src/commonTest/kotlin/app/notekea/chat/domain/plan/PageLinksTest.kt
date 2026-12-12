package app.notekea.chat.domain.plan

import kotlin.test.Test
import kotlin.test.assertEquals

/** A note's link to a page the model retyped as `…-a-lisbo.html` (the live web suite, 2026-12-12). */
class PageLinksTest {
    private val page = "https://www.skyscanner.es/rutas-aereas/mad/lis/madrid-barajas-a-lisboa.html"
    private val cited = listOf("[$page]($page)", "[[Trip to Lisbon]]")

    @Test
    fun `an address a letter off the page's is set back to it, the right one and another stay`() {
        val texts = listOf(
            "Vuelo a 25 € [fuente](https://www.skyscanner.es/rutas-aereas/mad/lis/madrid-barajas-a-lisbo.html).",
            "Vuelo a 25 € ($page).",
            "Más en https://www.example.org/otra-pagina."
        )

        assertEquals(
            expected = listOf(
                "Vuelo a 25 € [fuente]($page).",
                "Vuelo a 25 € ($page).",
                "Más en https://www.example.org/otra-pagina."
            ),
            actual = texts.map { PageLinks.kept(text = it, cited = cited) }
        )
    }

    @Test
    fun `a note written from notes alone is kept as it is`() {
        val text = "Ver https://www.skyscanner.es/rutas-aereas/mad/lis/madrid-barajas-a-lisbo.html"

        assertEquals(
            expected = text,
            actual = PageLinks.kept(text = text, cited = listOf("[[Trip to Lisbon]]"))
        )
    }
}
