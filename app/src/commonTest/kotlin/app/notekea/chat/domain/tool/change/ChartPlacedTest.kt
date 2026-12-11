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
 * A chart drawn again in a turn keeps its new drawing (the 12B put right a step it had made up, 2026-12-10), in the
 * folder either drawing names, so a drawing put right never leaves the folder the task named.
 */
class ChartPlacedTest {
    // The redraw fix: a chart drawn again keeps its new drawing, wherever either drawing names the folder.
    @Test
    fun `a chart drawn again keeps its new drawing, in either drawing's folder`() = runTest {
        val folders = listOf(null to "Projects", "Projects" to null).map { (first, second) ->
            val context = ToolContext(
                vaultPath = VAULT,
                notes = listOf("Projects/Plan.md").map { entry(path = it) },
                task = "make a chart of the pros and cons of working from home in Projects",
                openNote = null
            )

            val drawings = listOf(first to "## Pros\n- No commute\n- Serve", second to DRAWN)

            drawings.forEach { (folder, text) ->
                val arguments = mapOf("title" to "Working from home", "text" to text) +
                    listOfNotNull(
                        folder?.let {
                            "folder" to it
                        }
                    )

                ChangeTools.makeChart.run(
                    call = ToolCall(name = ChangeTools.makeChart.name, arguments = arguments),
                    context = context
                )
            }

            context.work.changes.map {
                it[ActionField.TEXT] to it[ActionField.FOLDER]
            }
        }

        assertEquals(
            expected = listOf(listOf(DRAWN to "Projects"), listOf(DRAWN to "Projects")),
            actual = folders
        )
    }

    private companion object {
        const val DRAWN = "## Pros\n- No commute\n## Cons\n- Loneliness"
    }
}
