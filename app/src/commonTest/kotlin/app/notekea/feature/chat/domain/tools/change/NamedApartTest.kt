package app.notekea.feature.chat.domain.tools.change

import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.feature.chat.domain.frame.FrameCount
import app.notekea.feature.chat.domain.frame.TaskFrame
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.tools.replyOf
import app.notekea.feature.chat.domain.turn.TurnTask
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class NamedApartTest {
    private val budgets = listOf(
        titled("Lab/Budget.md", "Lab consumables budget 2026-27"),
        titled("Travel/Budget.md", "Travel budget 2026-27")
    )

    private val team = listOf(
        titled("Admin/Budget.md", "Team budget 2026: conferences and tools"),
        titled("Hiring/Budget.md", "Hiring budget")
    )

    private fun titled(path: String, title: String): NoteEntry = entry(
        path,
        metadata = NoteMetadata.NONE.copy(title = title)
    )

    private suspend fun said(
        task: String,
        note: String,
        notes: List<NoteEntry> = budgets
    ): String = replyOf(
        ChangeTools.setProperty,
        ToolContext(
            VAULT,
            notes,
            TurnTask(task),
            null,
            frame = TaskFrame(
                emptyList(),
                FrameCount.ONE,
                emptyList()
            )
        ),
        "notes" to note,
        "property" to "status",
        "value" to "paid"
    ).substringBefore(".")

    @Test
    fun `a note the task tells apart by its folder or its title is changed, and one it does not is asked about`() =
        runTest {
            assertEquals(
                listOf(
                    "set_property: added",
                    "set_property: added",
                    "set_property: not added yet",
                    "set_property: not added yet"
                ),
                listOf(
                    said("set the formalin's status to paid in the lab budget", "Lab/Budget"),
                    said(
                        "set the Lintora invoice's status to paid in the team budget",
                        "Admin/Budget",
                        team
                    ),
                    said("set the formalin's status to paid in the budget", "Lab/Budget"),
                    said("set the formalin's status to paid in the lab budget", "Travel/Budget")
                )
            )
        }

    @Test
    fun `a short word of a title tells no note apart, only one of a folder`() = runTest {
        val notes = listOf(titled("new/Plan.md", "Plan"), titled("Old/Plan.md", "Plan and the rest"))

        assertEquals(
            listOf("set_property: added", "set_property: not added yet"),
            listOf(
                said("set the status of the new plan to paid", "new/Plan", notes),
                said("set the status and the date of the plan to paid", "Old/Plan", notes)
            )
        )
    }
}
