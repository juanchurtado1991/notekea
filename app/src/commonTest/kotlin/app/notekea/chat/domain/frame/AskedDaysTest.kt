package app.notekea.chat.domain.frame

import kotlin.test.Test
import kotlin.test.assertEquals

/** The days a thing is told by, never those it is only counted from. */
class AskedDaysTest {
    private fun isTold(said: String, note: String): Boolean = AskedDays(said, "2026-12-22").isWrittenIn(note)

    // The final review of 2026-12-28: "the meeting five weeks after January 15" was told by January.
    @Test
    fun `a day counted from another by a span that is not read is not that other day`() {
        assertEquals(
            listOf(true, true, false, false, false, false),
            listOf(
                "yesterday's meeting" to "Meeting 2026-12-21",
                "la reunión de anteayer" to "Reunión 2026-12-20",
                "the meeting five weeks after yesterday" to "Meeting 2026-12-21",
                "la reunión de la semana antes del 15 de enero" to "Reunión 2026-01-15",
                "the meeting five weeks after January 15" to "Meeting 2026-01-20",
                "the meeting five weeks after the week of 2026-12-09" to "Meeting 2026-12-11"
            ).map { (said, note) -> isTold(said, note) }
        )
    }

    @Test
    fun `a day beside a word that only places it still tells the thing`() {
        assertEquals(
            listOf(true, true, true, false),
            listOf(
                "the notes from yesterday" to "Notes 2026-12-21",
                "las notas del 15 de enero" to "Notas 2026-01-15",
                "the notes of the week of 2026-12-09" to "Notes 2026-12-11",
                "the notes of the week of 2026-12-09" to "Notes 2026-12-14"
            ).map { (said, note) -> isTold(said, note) }
        )
    }
}
