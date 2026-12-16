package app.notekea.chat.domain.prompt

import kotlin.test.Test
import kotlin.test.assertEquals

/** What the writer is told when the request itself lists what the note holds (practice 11, 2026-12-15). */
class WriteGivenTest {
    private fun isGiven(request: String, isGeneral: Boolean = true): Boolean = WritePrompt
        .fromNotes(
            request = request,
            what = "the note",
            sources = listOf("[[Arepas]]" to "Corn flour and water."),
            isGeneral = isGeneral
        )
        .first()
        .text
        .contains(other = "The request itself lists")

    @Test
    fun `only a request that lists its things is told to write them all, never from pages`() {
        val listing = "creame una receta de guacamole: 3 aguacates, 1 limon, cilantro"

        assertEquals(
            expected = listOf(true, false, false, false),
            actual = listOf(
                isGiven(request = listing),
                isGiven(request = "make a note about focus and meetings"),
                isGiven(request = "recuérdamelo a las 10:30, por favor"),
                isGiven(request = listing, isGeneral = false)
            )
        )
    }
}
