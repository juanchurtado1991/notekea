package app.notekea.feature.chat.domain.prompt

import app.notekea.feature.chat.domain.turn.TurnTask
import kotlin.test.Test
import kotlin.test.assertEquals

class WriteGivenTest {
    private fun isGiven(request: String, isGeneral: Boolean = true): Boolean = WritePrompt
        .fromNotes(
            request = TurnTask(request),
            what = "the note",
            sources = listOf("[[Arepas]]" to "Corn flour and water."),
            isGeneral = isGeneral
        ).first()
        .text
        .contains("What the request itself gives for the note")

    @Test
    fun `a request's own items are to be written whether or not a colon comes before them, never from pages`() {
        val listing = "creame una receta de guacamole: 3 aguacates, 1 limon, cilantro"
        val sentence = "schreib ein Rezept für Guacamole mit 3 Avocados und einer Limette"

        assertEquals(
            listOf(true, true, false),
            listOf(
                isGiven(listing),
                isGiven(sentence),
                isGiven(listing, false)
            )
        )
    }
}
