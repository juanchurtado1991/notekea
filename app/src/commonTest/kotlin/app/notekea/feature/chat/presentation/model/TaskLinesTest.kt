package app.notekea.feature.chat.presentation.model

import kotlin.test.Test
import kotlin.test.assertEquals

class TaskLinesTest {
    @Test
    fun `a move made again right after itself is one line, counted`() {
        val read = AgentMoveLine("read", "CV")
        val fetch = AgentMoveLine("fetch", "https://a.sv")

        assertEquals(listOf(read to 3, fetch to 1, read to 1), TaskLines.folded(listOf(read, read, read, fetch, read)))
    }
}
