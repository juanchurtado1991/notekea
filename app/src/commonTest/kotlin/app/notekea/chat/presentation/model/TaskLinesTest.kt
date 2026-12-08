package app.notekea.chat.presentation.model

import kotlin.test.Test
import kotlin.test.assertEquals

/** The developer's screenshot of 2026-12-07: "Looked at the tasks" seven times, a move made again a line each. */
class TaskLinesTest {
    @Test
    fun `a move made again right after itself is one line, counted`() {
        val read = AgentMoveLine(move = "read", target = "CV")
        val fetch = AgentMoveLine(move = "fetch", target = "https://a.sv")

        assertEquals(
            expected = listOf(read to 3, fetch to 1, read to 1),
            actual = TaskLines.folded(moves = listOf(read, read, read, fetch, read))
        )
    }
}
