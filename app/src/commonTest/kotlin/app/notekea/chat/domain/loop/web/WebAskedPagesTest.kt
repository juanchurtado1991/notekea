package app.notekea.chat.domain.loop.web

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The developer's use of 2026-12-07: "creame una nota de este pdf", a CV naming four shopping malls' sites, had the
 * chat read the four. The pages a request asks for are those of the person's own words and the sources they ticked.
 */
class WebAskedPagesTest {
    @Test
    fun `the pages asked are the person's and the ticked ones, never those of a file attached`() {
        val attached =
            "creame una nota de este pdf\n\nDaniela Pérez\nProyectos: https://www.galerias.com.sv/ y " +
                "https://www.millennium-plaza.com/"

        val ticked =
            "busca en internet qué es Ghost\n\nhttps://ghost.dev/\nhttps://github.com/ghost"

        val written = "guarda https://ghost.dev/docs como nota"

        assertEquals(
            expected = listOf(
                emptyList(),
                listOf("https://ghost.dev/", "https://github.com/ghost"),
                listOf("https://ghost.dev/docs")
            ),
            actual = listOf(attached, ticked, written).map { WebAsked.pagesOf(task = it) }
        )
    }
}
