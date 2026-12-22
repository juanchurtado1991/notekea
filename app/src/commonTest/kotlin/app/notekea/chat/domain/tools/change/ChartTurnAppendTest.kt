package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.skill.BuiltInSkills
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The user suite on main, 2026-12-09: "agrégale al gráfico un paso" drew the chart again and appended the step to the
 * recipe as well. A chart's turn appends only the chart's embed.
 */
class ChartTurnAppendTest {
    private suspend fun addedOf(text: String): Int {
        val context = ToolContext(
            VAULT,
            listOf(entry("Recipes/Arepas.md")),
            "agrégale al gráfico un paso para servirlas con queso",
            null,
            skill = BuiltInSkills.all.first { it.name == "flowchart" }
        )

        ChangeTools.append.run(
            ToolCall(
                ChangeTools.append.name,
                mapOf("note" to "Recipes/Arepas", "text" to text)
            ),
            context
        )

        return context.work.changes.size
    }

    @Test
    fun `a chart's turn appends the chart's embed, never a step of it`() = runTest {
        assertEquals(
            listOf(0, 0, 1),
            listOf(
                addedOf("Serve with cheese."),
                addedOf("Serve with cheese.\n![[Cómo preparar Arepas.canvas]]"),
                addedOf("![[Cómo preparar Arepas.canvas]]")
            )
        )
    }
}
