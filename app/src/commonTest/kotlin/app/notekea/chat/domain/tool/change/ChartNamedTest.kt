package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.ToolContext
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The user suite of 2026-12-08: "agrégale al gráfico un paso" called append on the chart, was told no note has its
 * name, and appended the step to the recipe instead. A change of a note that names a chart says how a chart changes.
 */
class ChartNamedTest {
    @Test
    fun `a change of a note that names a chart is told to draw the chart again, and nothing is added`() =
        runTest {
            val context = ToolContext(
                vaultPath = VAULT,
                notes = listOf("Recipes/Arepas.md", "Recipes/Cómo preparar Arepas.canvas").map {
                    entry(path = it)
                },
                task = "agrégale al gráfico un paso para servirlas con queso",
                openNote = null
            )

            val result = ChangeTools.append.run(
                call = ToolCall(
                    name = ChangeTools.append.name,
                    arguments = mapOf("note" to "Cómo preparar Arepas", "text" to "Servir con queso")
                ),
                context = context
            )

            assertEquals(
                expected = "append: not added. \"Cómo preparar Arepas\" is a chart, not a note: a chart is changed by " +
                    "calling make_chart again with its title \"Cómo preparar Arepas\" and folder \"Recipes\", the whole " +
                    "chart written with the change. No note is changed." to 0,
                actual = result.forModel to context.work.changes.size
            )
        }
}
