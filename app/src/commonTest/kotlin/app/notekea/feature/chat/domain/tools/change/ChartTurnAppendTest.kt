package app.notekea.feature.chat.domain.tools.change

import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.feature.chat.domain.skill.BuiltInSkills
import app.notekea.feature.chat.domain.tools.ToolCall
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.turn.TurnTask
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class ChartTurnAppendTest {
    private suspend fun addedOf(text: String): Int {
        val context = ToolContext(
            VAULT,
            listOf(entry("Recipes/Arepas.md")),
            TurnTask("agrégale al gráfico un paso para servirlas con queso"),
            null,
            skill = BuiltInSkills.all.first { it.name == "flowchart" }
        )

        ChangeTools.append.run(
            ToolCall(ChangeTools.append.name, mapOf("note" to "Recipes/Arepas", "text" to text)),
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
