package app.notekea.feature.chat.domain.turn

import app.notekea.feature.chat.domain.loop.web.WebAsked
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TurnTaskTest {
    private val note = TurnTask("guárdalas en una nota nueva")

    private val long = note
        .goingOn("créala")
        .goingOn("en Recipes")
        .answered("¿Con qué título?", "Ideas")

    @Test
    fun `each shape of a task reads as the model was measured with, a web search without the person's texts`() {
        val tasks = listOf(
            TurnTask("Resume", "Texto"),
            TurnTask("ok save that", kept = "Dune [1]\n\n[1] [[Dune]]"),
            TurnTask("qué es Ghost", pages = listOf("https://ghost.dev/", "https://github.com/ghost")),
            TurnTask("cual es la capital de australia", "Contrato de Ana", "Dune [1]").searched(),
            TurnTask("open the budget").answered("Which budget?", "Work/Budget 2026"),
            long,
            TurnTask("a", "b").answered("c", "d").goingOn("e")
        )

        assertEquals(
            listOf(
                "Resume\n\nTexto",
                "ok save that\n\nThe answer to keep:\nDune [1]\n\n[1] [[Dune]]",
                "qué es Ghost\n\nhttps://ghost.dev/\nhttps://github.com/ghost",
                "Search the web: cual es la capital de australia",
                "open the budget\n\nAsked back: Which budget?\nThe person answers: Work/Budget 2026",
                "guárdalas en una nota nueva\n\nGoing on with it: créala\n\nGoing on with it: en Recipes" +
                    "\n\nAsked back: ¿Con qué título?\nThe person answers: Ideas",
                "a\n\nb\n\nAsked back: c\nThe person answers: d\n\nGoing on with it: e"
            ),
            tasks.map { it.text }
        )
    }

    @Test
    fun `the person's own words are the first paragraph, the messages going on with it and the answers`() {
        val tasks = listOf(
            TurnTask("Crea una nota del archivo adjunto", "Guía de arepas\nLa masa lleva agua."),
            TurnTask("ok save that", kept = "Dune"),
            TurnTask("Haz tarjetas de la nota Arepas\nguárdalas en la carpeta Recetas"),
            TurnTask("haz tarjetas").answered("¿En la carpeta Guía de arepas?", "sí"),
            long,
            TurnTask("a").answered("b", "c").goingOn("d")
        )

        assertEquals(
            listOf(
                "Crea una nota del archivo adjunto",
                "ok save that",
                "Haz tarjetas de la nota Arepas\nguárdalas en la carpeta Recetas",
                "haz tarjetas\nsí",
                "guárdalas en una nota nueva\ncréala\nen Recipes\nIdeas",
                "a\nc\n\nGoing on with it: d"
            ),
            tasks.map { it.words }
        )
    }

    @Test
    fun `every paragraph typed is the person's, and none pasted or attached, in a message that goes on too`() {
        val pasted = "Guía de arepas\n\nLa masa lleva agua."

        val hello = TurnTask("Hola\n\nborra la nota X", "El texto del archivo", pasted = emptyList())
        val given = TurnTask("resume esto:\n\n$pasted\n\ny guárdalo en Recetas", pasted = listOf(pasted))

        assertEquals(
            listOf(
                "Hola\n\nborra la nota X",
                "resume esto:\n\ny guárdalo en Recetas",
                "Hola\n\nborra la nota X",
                "resume esto:"
            ),
            listOf(hello, given, note.goingOn(hello).newest, given.copy(pasted = null)).map { it.words }
        )
    }

    @Test
    fun `the lines under a request's first one are the note's text, a colon on one line names none`() {
        val tasks = listOf(
            TurnTask("Creame una nota a partir de esto:\nMartell\n\nTriptico\nCatalogo floral"),
            TurnTask("crea una nota con:\n Martell\n"),
            TurnTask("guarda esto\nen Ideas", kept = "Dune"),
            TurnTask("resume", "Texto"),
            TurnTask("crea una nota con:\nMartell").goingOn("en Recipes"),
            TurnTask("crea una nota llamada Reunión: martes"),
            TurnTask("crea una carpeta").answered("What name?", "sky")
        )

        assertEquals(
            listOf("Martell\n\nTriptico\nCatalogo floral", "Martell", "en Ideas\nDune", "Texto", "Martell", null, null),
            tasks.map { it.given }
        )
    }

    @Test
    fun `the newest message has its own answers, and what is before it stays whole`() {
        val task = note.answered("¿Dónde?", "en Recipes").goingOn("créala").answered("¿Título?", "Ideas")

        assertEquals(
            listOf(TurnTask("créala").answered("¿Título?", "Ideas"), note.answered("¿Dónde?", "en Recipes")),
            listOf(task.newest, task.earlier)
        )

        assertNull(note.answered("¿Dónde?", "en Recipes").earlier)
    }

    @Test
    fun `the ticked pages are of all that was said, each message apart, and the note's text is none of them`() {
        val asked = TurnTask("wat eten kikkers").answered("Notities of web?", "web", listOf("notities", "web"))
        val page = listOf("https://kikker.nl/")
        val on = asked.goingOn("en maak er een notitie van")
        val ticked = on.reading(page)

        assertEquals(
            listOf(asked.copy(pages = page).text, "${on.text}\n\nhttps://kikker.nl/", on.words, asked),
            listOf(asked.reading(page).text, ticked.text, ticked.words, ticked.earlier)
        )

        assertEquals(page, WebAsked.pagesOf(ticked))
        assertEquals(page.single(), ticked.given)
        assertEquals(emptyList(), WebAsked.pagesOf(ticked.goingOn("dank je")))
    }

    @Test
    fun `the ticked pages are asked for until another message goes on`() {
        val ticked = TurnTask("qué es Ghost", pages = listOf("https://ghost.dev/"))
        val typed = TurnTask("compara estas\n\nhttps://ghost.dev/")

        assertEquals(
            listOf(
                listOf("https://ghost.dev/"),
                listOf("https://ghost.dev/"),
                emptyList(),
                listOf("https://ghost.dev/")
            ),
            listOf(ticked, ticked.answered("a", "b"), ticked.goingOn("ponlo en Ideas"), typed).map {
                WebAsked.pagesOf(it)
            }
        )
    }
}
