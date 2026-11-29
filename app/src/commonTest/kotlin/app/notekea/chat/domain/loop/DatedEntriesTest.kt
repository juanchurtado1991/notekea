package app.notekea.chat.domain.loop

import kotlin.test.Test
import kotlin.test.assertEquals

class DatedEntriesTest {
    private val sessions = listOf(
        "- Session 2 — shading — 2026-12-05 at 12:00",
        "- Session 1 — outline — 2026-11-14 at 10:00"
    )

    // The 12B's blind pool, seed 10, 2026-11-28: "push jonas becker's december session" was open between both.
    @Test
    fun `a month the task names keeps the entries dated in it, and one none or all are in keeps them all`() {
        assertEquals(
            expected = listOf(sessions.take(n = 1), sessions, sessions),
            actual = listOf(
                DatedEntries.of(
                    task = "push jonas becker's december session to 2026-12-12",
                    entries = sessions
                ),
                DatedEntries.of(
                    task = "pasa la sesión de enero",
                    entries = sessions
                ),
                DatedEntries.of(
                    task = "move the session to friday",
                    entries = sessions
                )
            )
        )
    }
}
