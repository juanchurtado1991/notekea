package app.notekea.chat.domain.plan

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Suite3 3 (batches 13 to 17, 2026-12-12): "anota esto: el dentista me dijo q vuelva en marzo…" had no way to its
 * note: create_note took no text from one line, and write_note had nothing to write it from. What a request
 * dictates after its asking words and a colon is its note's text; a colon with no asking words still names none.
 */
class WrittenDownTest {
    @Test
    fun `the words a request asks written down are its note's text`() {
        val requests = listOf(
            "anota esto: el dentista me dijo q vuelva en marzo y que use hilo dental todos los dias",
            "note this: the plumber comes on Friday",
            "crea una nota llamada Reunión: martes",
            "note that he moved to Lisbon",
            "make a note of Monday's decisions",
            "anota que Samuel ganó en el diario de hoy",
            "¿puedes anotar las tareas de la reunión de ayer?"
        )

        assertEquals(
            expected = listOf(
                "el dentista me dijo q vuelva en marzo y que use hilo dental todos los dias",
                "the plumber comes on Friday",
                null,
                null,
                null,
                null,
                null
            ),
            actual = requests.map { PastedText.of(request = it) }
        )
    }
}
