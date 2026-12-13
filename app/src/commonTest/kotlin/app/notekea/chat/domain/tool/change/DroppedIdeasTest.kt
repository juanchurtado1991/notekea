package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.plan.ActionField
import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.ToolContext
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.RelativePath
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

            context.reads.add(note = KITCHEN, text = NOTE)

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

    // The review of the fix: a step put between two keeps both; a step of the recipe drawn out is held; an idea of
    // the task's own drawn out is held.
    @Test
    fun `a step put between drops nothing, a step or an asked idea drawn out is held`() = runTest {
        val held = listOf(
            listOf(STEPS, MORE_STEPS),
            listOf(STEPS, NO_COOK),
            listOf(WHOLE, NO_THREAT)
        ).map { (first, second) ->
            val context = ToolContext(
                vaultPath = VAULT,
                notes = listOf("Recipes/Arepas.md").map { entry(path = it) },
                task = "add a step to the chart: vendor does not confirm the counters",
                openNote = null
            )

            context.reads.add(note = AREPAS, text = RECIPE)
            isHeld(text = first, context = context)
            isHeld(text = second, context = context)
        }

        assertEquals(
            expected = listOf(false, true, true),
            actual = held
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
        val KITCHEN = RelativePath(value = "Projects/Kitchen.md")
        val AREPAS = RelativePath(value = "Recipes/Arepas.md")
        const val RECIPE = "Mix flour and water. Rest. Shape the discs. Cook them."
        const val NO_COOK = "Mix flour and water -> Shape the discs"
        const val NO_THREAT = "## Fortalezas\n- Budget of 4500 allocated\n- Wider sink planned"
        const val NOTE = "Budget 4500 allocated. Wider sink planned. Vendor confirms the counters."
        const val THREAT = "## Amenazas\n- Vendor does not confirm the counters"
        const val WHOLE = "## Fortalezas\n- Budget of 4500 allocated\n- Wider sink planned\n$THREAT"
        const val REWORDED = "## Fortalezas\n- Budget of 4500\n- Wider sink planned\n$THREAT"
        const val STEPS = "Mix flour and water -> Shape the discs\nShape the discs -> Cook them"
        const val RESTED = "Mix flour and water -> Rest\nRest -> Shape the discs"
        const val MORE_STEPS = "$RESTED\nShape the discs -> Cook them"
        const val SHORT = "## Fortalezas\n- Budget of 4500\n$THREAT"
    }
}
