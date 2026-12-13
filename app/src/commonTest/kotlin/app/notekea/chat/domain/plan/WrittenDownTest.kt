package app.notekea.chat.domain.plan

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Suite3 3 (batches 13 to 17, 2026-12-12): "anota esto: el dentista me dijo q vuelva en marzo…" had no way to its
 * note: create_note took no text from one line, and write_note had nothing to write it from. What a request asks
 * written down is its note's text; a colon with no asking words still names none.
 */
class WrittenDownTest {
    @Test
    fun `the words a request asks written down are its note's text`() {
        val requests = listOf(
            "anota esto: el dentista me dijo q vuelva en marzo y que use hilo dental todos los dias",
            "jot down that the plumber comes on Friday",
            "crea una nota llamada Reunión: martes",
            "note that he moved to Lisbon"
        )

        assertEquals(
            expected = listOf(
                "el dentista me dijo q vuelva en marzo y que use hilo dental todos los dias",
                "that the plumber comes on Friday",
                null,
                null
            ),
            actual = requests.map { PastedText.of(request = it) }
        )
    }
}
