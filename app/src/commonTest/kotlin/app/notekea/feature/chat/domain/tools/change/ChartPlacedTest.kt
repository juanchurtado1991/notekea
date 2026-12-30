package app.notekea.feature.chat.domain.tools.change

import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.tools.ToolCall
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.turn.TurnTask
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class ChartPlacedTest {
    @Test
    fun `a chart drawn again keeps its new drawing, in either drawing's folder`() = runTest {
        val folders = listOf(null to "Projects", "Projects" to null).map { (first, second) ->
            val context = ToolContext(
                VAULT,
                listOf("Projects/Plan.md").map { entry(it) },
                TurnTask("make a chart of the pros and cons of working from home in Projects"),
                null
            )

            val drawings = listOf(first to "## Pros\n- No commute", second to DRAWN)

            drawings.forEach { (folder, text) ->
                val arguments = mapOf("title" to "Working from home", "text" to text) +
                    listOfNotNull(
                        folder?.let {
                            "folder" to it
                        }
                    )

                ChangeTools.makeChart.run(ToolCall(ChangeTools.makeChart.name, arguments), context)
            }

            context.work.changes.map {
                it[ActionField.TEXT] to it[ActionField.FOLDER]
            }
        }

        assertEquals(listOf(listOf(DRAWN to "Projects"), listOf(DRAWN to "Projects")), folders)
    }

    private companion object {
        const val DRAWN = "## Pros\n- No commute\n## Cons\n- Loneliness"
    }
}
