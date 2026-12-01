package app.notekea.chat.domain.loop.frame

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
                ToldEntries.of(task = "pasa la sesión de enero", entries = sessions),
                ToldEntries.of(task = "move the session to friday", entries = sessions)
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
                ToldEntries.of(task = "push the session to 17:00", entries = sessions)
            )
        )
    }

    // The 12B's blind pool, seed 13, 2026-11-29: "change Priya's pickup time to 12:00" was open between her pickup
    // and her deposit of August.
    @Test
    fun `for a new day or time the one entry not dated in the past is meant, and a change with none stays open`() {
        val priya = listOf(
            "- Priya Nair — 11:30",
            "| Priya Nair | Purple | $750 | Received | 2026-08-15 |"
        )

        assertEquals(
            expected = listOf(priya.take(n = 1), sessions.take(n = 1), priya, sessions),
            actual = listOf(
                ToldEntries.of(
                    task = "change Priya's pickup time to 12:00",
                    entries = priya,
                    today = "2026-11-20"
                ),
                ToldEntries.of(
                    task = "move the session to friday",
                    entries = sessions,
                    today = "2026-11-20"
                ),
                ToldEntries.of(
                    task = "Priya paid, update it",
                    entries = priya,
                    today = "2026-11-20"
                ),
                ToldEntries.of(
                    task = "move the session to friday",
                    entries = sessions,
                    today = "2026-11-10"
                )
            )
        )
    }

    @Test
    fun `the one task box not ticked is meant, and two not ticked stay open`() {
        val boxes = listOf(
            "- [x] Traducción jurada del pasaporte",
            "- [ ] Traducción jurada del libro de familia"
        )

        val open = listOf(
            "- [ ] Traducción jurada del pasaporte",
            "- [ ] Traducción jurada del libro de familia"
        )

        assertEquals(
            expected = listOf(boxes.drop(n = 1), open),
            actual = listOf(
                ToldEntries.of(task = "marca como hecha la traducción jurada", entries = boxes),
                ToldEntries.of(task = "marca como hecha la traducción jurada", entries = open)
            )
        )
    }

    // The code review of 2026-11-30: the month of the new day kept the December training.
    @Test
    fun `the month of a day written whole is the new value's and keeps no entry`() {
        val trainings = listOf("- Training — 2026-11-19", "- Training — 2026-12-10")

        assertEquals(
            expected = trainings,
            actual = ToldEntries.of(task = "push the training back to Dec 3", entries = trainings)
        )
    }

    // The code review of 2026-12-01: "5pm" was taken for a code and kept the entry that already holds the new time.
    @Test
    fun `a time written with am or pm is no code, and is a new time`() {
        val calls = listOf("- Call with Ana — 5pm", "- Call with Ana — 10am")

        assertEquals(
            expected = listOf(calls, sessions.take(n = 1)),
            actual = listOf(
                ToldEntries.of(task = "move the call with Ana to 5pm", entries = calls),
                ToldEntries.of(
                    task = "push the session to 5 p.m.",
                    entries = sessions,
                    today = "2026-11-20"
                )
            )
        )
    }

    // The code review of 2026-12-01: "untick the sworn translation" was settled on the one box not ticked.
    @Test
    fun `a ticked box the model marked alone keeps the boxes open`() {
        val boxes = listOf(
            "- [x] Traducción jurada del pasaporte",
            "- [ ] Traducción jurada del libro de familia"
        )

        assertEquals(
            expected = boxes,
            actual = ToldEntries.of(
                task = "desmarca la traducción jurada",
                entries = boxes,
                marked = boxes.take(n = 1)
            )
        )
    }
}
