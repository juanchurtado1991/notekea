package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.plan.ActionField
import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.ToolContext
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The day a new note from a template is for, as the task says it, made a day by the code (the held-out 20). */
class NoteDateTest {
    private fun contextOf() = ToolContext(
        vaultPath = VAULT,
        notes = listOf("Templates/Meeting.md", "Meetings/Kickoff.md").map { entry(path = it) },
        task = "make a meeting note for my call w marta tomorrow, use the template",
        openNote = null,
        today = CalendarDate(year = 2026, month = 12, day = 11)
    )

    @Test
    fun `the day the task says is the note's date, one it does not say is refused`() = runTest {
        val dates = listOf("tomorrow", "friday").map { said ->
            val context = contextOf()

            ChangeTools.createNote.run(
                call = ToolCall(
                    name = "create_note",
                    arguments = mapOf(
                        "title" to "Call with Marta",
                        "folder" to "Meetings",
                        "template" to "Meeting",
                        "date" to said
                    )
                ),
                context = context
            )

            context.work.changes.singleOrNull()?.get(ActionField.DATE)
        }

        assertEquals(
            expected = listOf("2026-12-12", null),
            actual = dates
        )
    }
}
