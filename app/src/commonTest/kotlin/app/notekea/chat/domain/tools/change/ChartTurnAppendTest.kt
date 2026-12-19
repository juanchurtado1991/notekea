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
            vaultPath = VAULT,
            notes = listOf(entry(path = "Recipes/Arepas.md")),
            task = "agrégale al gráfico un paso para servirlas con queso",
            openNote = null,
            skill = BuiltInSkills.all.first { it.name == "flowchart" }
        )

        ChangeTools.append.run(
            call = ToolCall(
                name = ChangeTools.append.name,
                arguments = mapOf("note" to "Recipes/Arepas", "text" to text)
            ),
            context = context
        )

        return context.work.changes.size
    }

    @Test
    fun `a chart's turn appends the chart's embed, never a step of it`() = runTest {
        assertEquals(
            expected = listOf(0, 0, 1),
            actual = listOf(
                addedOf(text = "Serve with cheese."),
                addedOf(text = "Serve with cheese.\n![[Cómo preparar Arepas.canvas]]"),
                addedOf(text = "![[Cómo preparar Arepas.canvas]]")
            )
        )
    }
}
