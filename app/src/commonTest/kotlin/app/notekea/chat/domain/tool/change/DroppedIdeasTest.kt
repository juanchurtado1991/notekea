package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.plan.ActionField
import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.ToolContext
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Held-out 7 (batch 16, 2026-12-12): the kitchen's FODA was drawn whole, then again five times, and the last drawing,
 * the one kept, had lost five ideas. A drawing that leaves out ideas of the earlier one is held once, naming them.
 */
class DroppedIdeasTest {
    @Test
    fun `a chart drawn again without ideas of the earlier one is held once, then drawn as asked`() =
        runTest {
            val context = ToolContext(
                vaultPath = VAULT,
                notes = listOf("Projects/Kitchen.md").map { entry(path = it) },
                task = "ponle en amenazas que el proveedor no confirme las encimeras",
                openNote = null
            )

            val held = listOf(WHOLE, REWORDED, SHORT, SHORT).map { text ->
                isHeld(text = text, context = context)
            }

            val kept = context.work.changes.map { change ->
                change[ActionField.TEXT]
            }

            assertEquals(
                expected = listOf(listOf(false, false, true, false), listOf(SHORT)),
                actual = listOf(held, kept)
            )
        }

    private suspend fun isHeld(text: String, context: ToolContext): Boolean {
        val call = ToolCall(
            name = ChangeTools.makeChart.name,
            arguments = mapOf("title" to "FODA Kitchen", "text" to text)
        )

        val said = ChangeTools.makeChart.run(call = call, context = context).forModel

        return said.startsWith(prefix = "make_chart: not added yet")
    }

    private companion object {
        const val THREAT = "## Amenazas\n- Vendor does not confirm the counters"
        const val WHOLE = "## Fortalezas\n- Budget of 4500 allocated\n- Wider sink planned\n$THREAT"
        const val REWORDED = "## Fortalezas\n- Budget of 4500\n- Wider sink planned\n$THREAT"
        const val SHORT = "## Fortalezas\n- Budget of 4500\n$THREAT"
    }
}
