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
 * The Mac's probe of 2026-12-08: the E4B drew its pros and cons with headings, then again as one line with a folder,
 * and the line took the chart's place. Drawn again in a folder, a chart keeps its first drawing, put there.
 */
class ChartPlacedTest {
    @Test
    fun `a chart drawn again in a folder keeps its first drawing, in that folder`() = runTest {
        val context = ToolContext(
            vaultPath = VAULT,
            notes = listOf("Projects/Plan.md").map { entry(path = it) },
            task = "make a chart of the pros and cons of working from home in Projects",
            openNote = null
        )

        val drawn = "## Pros\n- No commute\n## Cons\n- Loneliness"

        listOf(
            mapOf("title" to "Working from home", "text" to drawn),
            mapOf("title" to "Working from home", "text" to "Pros: no commute. Cons: loneliness.", "folder" to "Projects")
        ).forEach {
            ChangeTools.makeChart.run(
                call = ToolCall(name = ChangeTools.makeChart.name, arguments = it),
                context = context
            )
        }

        assertEquals(
            expected = listOf(drawn to "Projects"),
            actual = context.work.changes.map {
                it[ActionField.TEXT] to it[ActionField.FOLDER]
            }
        )
    }
}
