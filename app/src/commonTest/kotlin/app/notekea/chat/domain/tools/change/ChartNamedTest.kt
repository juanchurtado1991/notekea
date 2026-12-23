package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.replyOf
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A change of a note that names a chart says how a chart changes. */
class ChartNamedTest {
    @Test
    fun `a change of a note that names a chart is told to draw the chart again, and nothing is added`() = runTest {
        val context = ToolContext(
            VAULT,
            listOf("Recipes/Arepas.md", "Recipes/Cómo preparar Arepas.canvas").map {
                entry(it)
            },
            TurnTask("agrégale al gráfico un paso para servirlas con queso"),
            null
        )

        val result = ChangeTools.append.run(
            ToolCall(
                ChangeTools.append.name,
                mapOf("note" to "Cómo preparar Arepas", "text" to "Servir con queso")
            ),
            context
        )

        assertEquals(
            "append: not added. \"Cómo preparar Arepas\" is a chart, not a note: a chart is changed by " +
                "calling make_chart again with its title \"Cómo preparar Arepas\" and folder \"Recipes\", the " +
                "whole " +
                "chart written with the change. No note is changed." to 0,
            result.forModel to context.work.changes.size
        )
    }

    // A chart is moved, renamed or linked as a file: told to draw it again, the model drew a second one (review).
    @Test
    fun `a chart named with its folder is told the same, and a move of it is not`() = runTest {
        val appended = runOf(
            ChangeTools.append,
            mapOf("text" to "Servir con queso")
        )

        val moved = runOf(
            ChangeTools.move,
            mapOf("target" to "Archive")
        )

        val chart = "is a chart, not a note"

        assertEquals(
            true to false,
            (chart in appended) to (chart in moved)
        )
    }

    // The first of the two was named, and drawn again over whichever the person meant.
    @Test
    fun `a name two charts share is asked about, and its path is the chart it names`() = runTest {
        val context = ToolContext(
            VAULT,
            listOf("Home/Plan.canvas", "Work/Plan.canvas").map { entry(it) },
            TurnTask("add a step to the Plan chart"),
            null
        )

        val told = listOf("Plan", "Work/Plan").map {
            replyOf(ChangeTools.append, context, mapOf("note" to it, "text" to "Serve"))
        }

        assertEquals(
            listOf(true, true),
            listOf(
                "2 charts are named \"Plan\": Home/Plan.canvas, Work/Plan.canvas. Ask the person" in told.first(),
                "title \"Plan\" and folder \"Work\"" in told.last()
            )
        )
    }

    private suspend fun runOf(tool: ChangeTool, arguments: Map<String, String>): String {
        val context = ToolContext(
            VAULT,
            listOf("Recipes/Arepas.md", "Recipes/Cómo preparar Arepas.canvas").map {
                entry(it)
            },
            TurnTask("agrégale al gráfico un paso"),
            null
        )

        return replyOf(tool, context, arguments + ("note" to "Recipes/Cómo preparar Arepas"))
    }
}
