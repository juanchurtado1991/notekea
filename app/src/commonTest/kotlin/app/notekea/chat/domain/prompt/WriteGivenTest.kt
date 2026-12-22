package app.notekea.chat.domain.prompt

import app.notekea.chat.domain.turn.TurnTask
import kotlin.test.Test
import kotlin.test.assertEquals

/** What the writer is told when the request itself lists what the note holds. */
class WriteGivenTest {
    private fun isGiven(request: String, isGeneral: Boolean = true): Boolean = WritePrompt
        .fromNotes(
            request = TurnTask(request),
            what = "the note",
            sources = listOf("[[Arepas]]" to "Corn flour and water."),
            isGeneral = isGeneral
        ).first()
        .text
        .contains("The request itself lists")

    @Test
    fun `only a request that lists its things is told to write them all, never from pages`() {
        val listing = "creame una receta de guacamole: 3 aguacates, 1 limon, cilantro"

        assertEquals(
            listOf(true, false, false, false),
            listOf(
                isGiven(listing),
                isGiven("make a note about focus and meetings"),
                isGiven("recuérdamelo a las 10:30, por favor"),
                isGiven(listing, false)
            )
        )
    }
}
