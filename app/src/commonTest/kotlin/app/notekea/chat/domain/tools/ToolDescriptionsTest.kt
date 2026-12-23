package app.notekea.chat.domain.tools

import app.notekea.chat.domain.loop.loopToolsets
import app.notekea.chat.domain.tools.lookup.RecallTool
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.domain.understand.WorkKind
import kotlin.test.Test
import kotlin.test.assertEquals

/** A tool's description says what it does, never the words of one task it once failed. */
class ToolDescriptionsTest {
    @Test
    fun `no description holds the words of one task`() {
        val toolsets = loopToolsets()

        val described = WorkKind.entries.joinToString("\n") {
            toolsets.of(it, TurnTask("how much did I spend?"), true).described()
        } + RecallTool().description

        val ofOneTask = listOf("servings", "Spent", "refunded", "finished true", "price of the sensor")

        assertEquals(emptyList<String>(), ofOneTask.filter { it in described })
    }
}
