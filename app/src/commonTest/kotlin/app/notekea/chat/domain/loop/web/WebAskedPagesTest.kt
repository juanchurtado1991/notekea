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

    // The review of 2026-12-07: a page a file attached names was clipped first, and a question of two paragraphs lost
    // the sources ticked under it.
    @Test
    fun `a page a file names is no page to keep, and ticked sources come under any question`() {
        val attached =
            "creame una nota de este pdf\n\nPortafolio en https://daniela.dev/ con mis proyectos."

        val ticked = "busca en internet qué es Ghost\n\nes una librería, creo\n\nhttps://ghost.dev/"

        assertEquals(
            expected = listOf(false, listOf("https://ghost.dev/")),
            actual = listOf(
                WebAsked.isOnePageGiven(task = attached),
                WebAsked.pagesOf(task = ticked)
            )
        )
    }
}
