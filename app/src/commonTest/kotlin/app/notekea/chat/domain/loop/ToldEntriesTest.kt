package app.notekea.chat.domain.loop

import kotlin.test.Test
import kotlin.test.assertEquals

class ToldEntriesTest {
    private val sessions = listOf(
        "- Session 2 — shading — 2026-12-05 at 12:00",
        "- Session 1 — outline — 2026-11-14 at 17:00"
    )

    private val requests = listOf(
        "| R-31 | 2026-10-29 | 1A | kitchen sink leak | open |",
        "| R-32 | 2026-11-03 | attic | leak in the attic, damp above 4A | open |"
    )

    // The 12B's blind pool, seed 10, 2026-11-28: "push jonas becker's december session" was open between both.
    @Test
    fun `a month the task names keeps the entries dated in it, and one none or all are in keeps them all`() {
        assertEquals(
            expected = listOf(sessions.take(n = 1), sessions, sessions),
            actual = listOf(
                ToldEntries.of(
                    task = "push jonas becker's december session to 2026-12-12",
                    entries = sessions
                ),
                ToldEntries.of(
                    task = "pasa la sesión de enero",
                    entries = sessions
                ),
                ToldEntries.of(
                    task = "move the session to friday",
                    entries = sessions
                )
            )
        )
    }

    // The 12B's blind pool, seed 10, 2026-11-28: "the leak in 1A" was open between the two leaks.
    @Test
    fun `a code of letters and digits the task writes keeps the entries that write it, a new time does not`() {
        assertEquals(
            expected = listOf(requests.take(n = 1), sessions),
            actual = listOf(
                ToldEntries.of(
                    task = "the plumber fixed the leak in 1A, close that request",
                    entries = requests
                ),
                ToldEntries.of(
                    task = "push the session to 17:00",
                    entries = sessions
                )
            )
        )
    }
}
