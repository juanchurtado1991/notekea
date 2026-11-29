package app.notekea.chat.domain.loop

import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

class LineRivalsTest {
    private val note = RelativePath(value = "Projects/Meetings.md")

    private val text = listOf(
        "# Meetings",
        "- 2026-11-20 10:00 — meeting with Ravi",
        "- 2026-11-28 15:00 — meeting with Ravi",
        "- 2026-11-22 09:00 — call with Ana"
    ).joinToString(separator = "\n")

    // The review of 2026-11-29, point 3: a change to one of two lines the task's words fit alike is asked about; a
    // day the old line writes tells it apart, a day that is only the new value does not.
    @Test
    fun `lines as meant as the one changed are found, and what its old line writes tells it apart`() {
        assertEquals(
            expected = listOf(
                listOf("- 2026-11-20 10:00 — meeting with Ravi", "- 2026-11-28 15:00 — meeting with Ravi"),
                emptyList(),
                listOf("- 2026-11-20 10:00 — meeting with Ravi", "- 2026-11-28 15:00 — meeting with Ravi")
            ),
            actual = listOf(
                LineRivals.of(
                    task = "move my meeting with ravi to 15:00",
                    note = note,
                    line = "- 2026-11-20 10:00 — meeting with Ravi",
                    text = text
                ),
                LineRivals.of(
                    task = "move my 2026-11-28 meeting with ravi to 16:00",
                    note = note,
                    line = "- 2026-11-28 15:00 — meeting with Ravi",
                    text = text
                ),
                LineRivals.of(
                    task = "move my meeting with ravi to 2026-11-29",
                    note = note,
                    line = "- 2026-11-20 10:00 — meeting with Ravi",
                    text = text
                )
            )
        )
    }
}
