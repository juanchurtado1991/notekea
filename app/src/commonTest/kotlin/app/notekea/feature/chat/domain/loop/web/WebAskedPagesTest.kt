package app.notekea.feature.chat.domain.loop.web

import app.notekea.feature.chat.domain.turn.TurnTask
import kotlin.test.Test
import kotlin.test.assertEquals

class WebAskedPagesTest {
    @Test
    fun `the pages asked are the person's and the ticked ones, never those of a file attached`() {
        val attached = TurnTask(
            "creame una nota de este pdf",
            "Daniela Pérez\nProyectos: https://www.galerias.com.sv/ y https://www.millennium-plaza.com/"
        )

        val ticked = TurnTask(
            "busca en internet qué es Ghost",
            pages = listOf("https://ghost.dev/", "https://github.com/ghost")
        )

        val written = TurnTask("guarda https://ghost.dev/docs como nota")

        assertEquals(
            listOf(
                emptyList(),
                listOf("https://ghost.dev/", "https://github.com/ghost"),
                listOf("https://ghost.dev/docs")
            ),
            listOf(attached, ticked, written).map { WebAsked.pagesOf(it) }
        )
    }

    @Test
    fun `a page a file names is no page to keep, and ticked sources come under any question`() {
        val attached =
            TurnTask("creame una nota de este pdf", "Portafolio en https://daniela.dev/\n\nhttps://daniela.dev/cv")

        val ticked = "busca en internet qué es Ghost\n\nes una librería, creo\n\nhttps://ghost.dev/"

        assertEquals(
            listOf(false, listOf("https://ghost.dev/")),
            listOf(WebAsked.isOnePageGiven(attached), WebAsked.pagesOf(TurnTask(ticked)))
        )
    }
}
