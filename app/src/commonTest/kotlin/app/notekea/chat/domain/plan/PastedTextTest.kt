package app.notekea.chat.domain.plan

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A person's report of 2026-12-04: "creame una nota a partir de esto:" and a list under it, in an empty vault, ended
 * in questions about folders, and with an untitled note open, in a note written from it that failed.
 */
class PastedTextTest {
    @Test
    fun `the lines under a request's first one, or what follows its colon, are the note's text`() {
        val requests = listOf(
            "Creame una nota a partir de esto:\nMartell\n\nTriptico\nCatalogo floral",
            "crea una nota con:\n Martell\n",
            "crea una nota de compras: leche y pan",
            "create a note called Shopping list",
            "crea una carpeta${PastedText.ASKED_BACK}What name?\nThe person answers: sky"
        )

        assertEquals(
            expected = listOf(
                "Martell\n\nTriptico\nCatalogo floral",
                "Martell",
                "leche y pan",
                null,
                null
            ),
            actual = requests.map { PastedText.of(request = it) }
        )
    }
}
