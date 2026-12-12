package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.plan.ActionField
import app.notekea.chat.domain.plan.ActionKind
import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.ToolContext
import app.notekea.chat.domain.tool.app.DateTool
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Suite3 2 and held-out 20 (2026-12-11): "a meeting note for my call w marta tomorrow, use the template" called
 * write_note from Templates/Meeting and another meeting; the note lost the template's properties and made up an agenda.
 */
class TemplateNoteTest {
    // The change kept for a write_note from the template and another meeting, for [task]: its kind and template.
    private suspend fun keptFor(
        task: String,
        notes: String = "Templates/Meeting\nMeetings/Design review"
    ): List<Any?> {
        val context = ToolContext(
            vaultPath = VAULT,
            notes = NOTES.map { entry(path = it) },
            task = task,
            openNote = null
        )

        val said = ChangeTools.writeNote.run(
            call = ToolCall(
                name = ChangeTools.writeNote.name,
                arguments = mapOf(
                    "title" to "Call with Marta",
                    "notes" to notes,
                    "text" to "a meeting note for the call with Marta"
                )
            ),
            context = context
        )

        val step = context.work.changes.singleOrNull() ?: error(said.forModel)
        return listOf(step.kind, step[ActionField.TEMPLATE])
    }

    @Test
    fun `a note written from the template the task asks for is made from it, one from notes it names stays so`() =
        runTest {
            val asked =
                keptFor(task = "make a meeting note for my call w marta tomorrow, use the template")

            val unasked = keptFor(task = "write a note about my call w marta from my meeting notes")

            val named = keptFor(
                task = "summarize Dune for my call w marta, use the template",
                notes = "Templates/Meeting\nBooks/Dune"
            )

            val byFolder = keptFor(
                task = "summarize the notes in my Books folder, use the template",
                notes = "Templates/Meeting\nBooks/Dune"
            )

            // A folder named as the template is names no source: the note is still made from the template.
            val daily = keptFor(
                task = "make today's daily note with the Daily template",
                notes = "Templates/Daily\nJournal/Daily/2026-12-10"
            )

            assertEquals(
                expected = listOf(
                    listOf(ActionKind.CREATE_NOTE, "Templates/Meeting"),
                    listOf(ActionKind.WRITE_FROM_NOTES, null),
                    listOf(ActionKind.WRITE_FROM_NOTES, null),
                    listOf(ActionKind.WRITE_FROM_NOTES, null),
                    listOf(ActionKind.CREATE_NOTE, "Templates/Daily")
                ),
                actual = listOf(asked, unasked, named, byFolder, daily)
            )
        }

    // Held-out 20 (2026-12-12): "my call w marta tomorrow" made from the template was dated today. The day is the
    // one the date tool read from the person's words; a phrase they did not write, or none, leaves it now.
    @Test
    fun `a note from a template is dated the day the date tool read from the person's words`() =
        runTest {
            val dated = listOf("tomorrow", "next week", null).map { phrase ->
                val context = ToolContext(
                    vaultPath = VAULT,
                    notes = NOTES.map { entry(path = it) },
                    task = "make a meeting note for my call w marta tomorrow, use the template",
                    openNote = null,
                    today = CalendarDate(year = 2026, month = 12, day = 11)
                )

                phrase?.let {
                    DateTool().run(
                        call = ToolCall(
                            name = DateTool.NAME,
                            arguments = mapOf(DateTool.PHRASE to it)
                        ),
                        context = context
                    )
                }

                ChangeTools.createNote.run(
                    call = ToolCall(
                        name = ChangeTools.createNote.name,
                        arguments = mapOf("title" to "Call with Marta", "template" to "Templates/Meeting")
                    ),
                    context = context
                )

                context.work.changes.single()[ActionField.DUE]
            }

            assertEquals(
                expected = listOf("2026-12-12", null, null),
                actual = dated
            )
        }

    private companion object {
        val NOTES = listOf(
            "Templates/Meeting.md",
            "Templates/Daily.md",
            "Meetings/Design review.md",
            "Books/Dune.md",
            "Journal/Daily/2026-12-10.md"
        )
    }
}
