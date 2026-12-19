package app.notekea.chat.domain.writing

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A person's report of 2026-12-04: "creame una nota a partir de esto:" and a list under it, in an empty vault, ended
 * in questions about folders, and with an untitled note open, in a note written from it that failed.
 */
class PastedTextTest {
    @Test
    fun `the lines under a request's first one are the note's text, a colon on one line names none`() {
        val requests = listOf(
            "Creame una nota a partir de esto:\nMartell\n\nTriptico\nCatalogo floral",
            "crea una nota con:\n Martell\n",
            "crea una nota llamada Reunión: martes",
            "crea una nota con un resumen de: Dune",
            "create a note called Shopping list",
            "crea una carpeta${PastedText.ASKED_BACK}What name?\nThe person answers: sky",
            "crea una nota con:\nMartell${PastedText.GOES_ON}en Recipes"
        )

        assertEquals(
            expected = listOf(
                "Martell\n\nTriptico\nCatalogo floral",
                "Martell",
                null,
                null,
                null,
                null,
                "Martell"
            ),
            actual = requests.map { PastedText.of(request = it) }
        )
    }

    @Test
    fun `a request's own words are its first paragraph, the messages going on with it and the answers`() {
        val back = PastedText.ASKED_BACK
        val answers = PastedText.ANSWERS
        val goes = PastedText.GOES_ON

        val requests = listOf(
            "Crea una nota del archivo adjunto\n\nGuía de arepas\nLa masa lleva agua.",
            "Haz tarjetas de la nota Arepas\nguárdalas en la carpeta Recetas",
            "crea una carpeta${back}What name?${answers}sky",
            "haz tarjetas$back¿En la carpeta Guía de arepas?${answers}sí",
            "guárdalas en una nota nueva${goes}créala${goes}en Recipes$back¿Con qué título?${answers}Ideas"
        )

        assertEquals(
            expected = listOf(
                "Crea una nota del archivo adjunto",
                "Haz tarjetas de la nota Arepas\nguárdalas en la carpeta Recetas",
                "crea una carpeta\nsky",
                "haz tarjetas\nsí",
                "guárdalas en una nota nueva\ncréala\nen Recipes\nIdeas"
            ),
            actual = requests.map { PastedText.wordsOf(request = it) }
        )
    }
}
