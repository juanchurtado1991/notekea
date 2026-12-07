package app.notekea.chat.domain.plan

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
            "crea una carpeta${PastedText.ASKED_BACK}What name?\nThe person answers: sky"
        )

        assertEquals(
            expected = listOf(
                "Martell\n\nTriptico\nCatalogo floral",
                "Martell",
                null,
                null,
                null,
                null
            ),
            actual = requests.map { PastedText.of(request = it) }
        )
    }

    @Test
    fun `a request's own words leave out its pasted text and keep an answer to a question back`() {
        val asked = "crea una carpeta${PastedText.ASKED_BACK}What name?\nThe person answers: sky"

        val requests = listOf(
            "Crea una nota del archivo adjunto\n\nGuía de arepas\nLa masa lleva agua.",
            asked,
            "make cards of Arepas"
        )

        assertEquals(
            expected = listOf("Crea una nota del archivo adjunto", asked, "make cards of Arepas"),
            actual = requests.map { PastedText.wordsOf(request = it) }
        )
    }
}
