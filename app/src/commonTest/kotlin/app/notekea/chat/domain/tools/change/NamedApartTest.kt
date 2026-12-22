package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.frame.FrameCount
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteMetadata
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A change to one of two notes that share a name is not held when the task tells it apart by a word only it is
 * called by, a folder, its title or an alias: the E4B's dev round of 2026-11-25 asked "Lab/Budget or Travel/Budget?"
 * for "mark the formalin as paid in the lab budget".
 */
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
    ): String = ChangeTools
        .setProperty
        .run(
            call = ToolCall(
                ChangeTools.setProperty.name,
                mapOf(
                    "notes" to note,
                    "property" to "status",
                    "value" to "paid"
                )
            ),
            context = ToolContext(
                VAULT,
                notes,
                task,
                null,
                frame = TaskFrame(
                    emptyList(),
                    FrameCount.ONE,
                    emptyList()
                )
            )
        ).forModel
        .substringBefore(".")

    // The path of the note NamedApart tells apart in [task], if one.
    private fun toldOf(task: String, notes: List<NoteEntry>): String? = NamedApart
        .of(task, notes)
        ?.file
        ?.path
        ?.value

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
                    said(
                        "set the formalin's status to paid in the lab budget",
                        "Lab/Budget"
                    ),
                    said(
                        "set the Lintora invoice's status to paid in the team budget",
                        "Admin/Budget",
                        team
                    ),
                    said(
                        "set the formalin's status to paid in the budget",
                        "Lab/Budget"
                    ),
                    said(
                        "set the formalin's status to paid in the lab budget",
                        "Travel/Budget"
                    )
                )
            )
        }

    @Test
    fun `a short word of a title tells no note apart, only one of a folder`() {
        val notes = listOf(
            titled("Old/Plan.md", "Plan and the rest"),
            titled("New/Plan.md", "Plan")
        )

        assertEquals(
            listOf("New/Plan.md", null),
            listOf(
                toldOf("add a line to the new plan", notes),
                toldOf("add this and that to the plan", notes)
            )
        )
    }
}
