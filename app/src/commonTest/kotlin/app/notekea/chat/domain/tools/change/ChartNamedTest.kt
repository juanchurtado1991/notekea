package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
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

    // A chart is moved, renamed or linked as a file: told to draw it again, the model drew a second one (review).
    @Test
    fun `a chart named with its folder is told the same, and a move of it is not`() = runTest {
        val appended = runOf(
            tool = ChangeTools.append,
            arguments = mapOf("text" to "Servir con queso")
        )

        val moved = runOf(
            tool = ChangeTools.move,
            arguments = mapOf("target" to "Archive")
        )

        val chart = "is a chart, not a note"

        assertEquals(
            expected = true to false,
            actual = (chart in appended) to (chart in moved)
        )
    }

    private suspend fun runOf(tool: ChangeTool, arguments: Map<String, String>): String {
        val context = ToolContext(
            vaultPath = VAULT,
            notes = listOf("Recipes/Arepas.md", "Recipes/Cómo preparar Arepas.canvas").map {
                entry(path = it)
            },
            task = "agrégale al gráfico un paso",
            openNote = null
        )

        val call = ToolCall(
            name = tool.name,
            arguments = arguments + ("note" to "Recipes/Cómo preparar Arepas")
        )

        return tool.run(call = call, context = context).forModel
    }
}
