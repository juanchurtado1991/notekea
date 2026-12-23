package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.model.SaidWords
import app.notekea.chat.domain.model.WordsQuestions
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.app.DateTool
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.domain.understand.Asked
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A note written from a template keeps the template's properties and makes up nothing from other notes. */
class TemplateNoteTest {
    // The change kept for a write_note from the template and another meeting, for [task]: its kind and template.
    private suspend fun keptFor(
        task: String,
        notes: String = "Templates/Meeting\nMeetings/Design review"
    ): List<Any?> {
        val context = ToolContext(
            VAULT,
            NOTES.map { entry(it) },
            TurnTask(task),
            null,
            words = SaidWords(
                WordsQuestions.NEW_NOTE to listOf(if ("template" in task) "template" else "")
            )
        )

        val said = ChangeTools.writeNote.run(
            ToolCall(
                ChangeTools.writeNote.name,
                mapOf(
                    "title" to "Call with Marta",
                    "notes" to notes,
                    "text" to "a meeting note for the call with Marta"
                )
            ),
            context
        )

        val step = context.work.changes.singleOrNull() ?: error(said.forModel)
        return listOf(step.kind, step[ActionField.TEMPLATE])
    }

    @Test
    fun `a note written from the template the task asks for is made from it, one from notes it names stays so`() =
        runTest {
            val asked = keptFor("make a meeting note for my call w marta tomorrow, use the template")

            val unasked = keptFor("write a note about my call w marta from my meeting notes")

            val named = keptFor(
                "summarize Dune for my call w marta, use the template",
                "Templates/Meeting\nBooks/Dune"
            )

            val byFolder = keptFor(
                "summarize the notes in my Books folder, use the template",
                "Templates/Meeting\nBooks/Dune"
            )

            // A folder named as the template is names no source: the note is still made from the template.
            val daily = keptFor(
                "make today's daily note with the Daily template",
                "Templates/Daily\nJournal/Daily/2026-12-10"
            )

            assertEquals(
                listOf(
                    listOf(ActionKind.CREATE_NOTE, "Templates/Meeting"),
                    listOf(ActionKind.WRITE_FROM_NOTES, null),
                    listOf(ActionKind.WRITE_FROM_NOTES, null),
                    listOf(ActionKind.WRITE_FROM_NOTES, null),
                    listOf(ActionKind.CREATE_NOTE, "Templates/Daily")
                ),
                listOf(asked, unasked, named, byFolder, daily)
            )
        }

    // Suite 2 (2026-12-16): the fifth write_note of one title named two meetings and no template.
    @Test
    fun `a note the proposal makes from a template stays so when written again from notes the task does not name`() =
        runTest {
            val kept = listOf(
                "Call with Marta" to null,
                "Another note" to null,
                "Call with Marta" to "Archive"
            ).map { (title, folder) ->
                val context = ToolContext(
                    VAULT,
                    NOTES.map { entry(it) },
                    TurnTask("new meeting note for a call with Marta about the sidebar, use my meeting template"),
                    null,
                    words = SaidWords(WordsQuestions.NEW_NOTE to listOf("my meeting template"))
                )

                ChangeTools.createNote.run(
                    ToolCall(
                        ChangeTools.createNote.name,
                        mapOf("title" to "Call with Marta", "template" to "Templates/Meeting")
                    ),
                    context
                )

                val again = PlannedStep(
                    ActionKind.WRITE_FROM_NOTES,
                    mapOf(ActionField.TITLE to title) +
                        listOfNotNull(
                            folder?.let {
                                ActionField.FOLDER to it
                            }
                        ),
                    listOf("Meetings/Design review")
                )

                TemplateNote.of(
                    step = again,
                    context = context,
                    isAsked = true
                )[ActionField.TEMPLATE]
            }

            assertEquals(
                listOf("Templates/Meeting", null, null),
                kept
            )
        }

    // Held-out 20 (2026-12-12): "my call w marta tomorrow" made from the template was dated today. The day is the
    // one the date tool read, whichever was called first; a day the request does not name, a day
    // a task is due, or today leave it now.
    @Test
    fun `a note from a template is dated the day the date tool read from the person's words`() = runTest {
        val marta = "make a meeting note for my call w marta tomorrow, use the template"

        val slides = "make a meeting note from the template and add a task: send the slides tomorrow"

        val dated = listOf(
            datedFor(marta, "+1d", true, "+1d"),
            datedFor(marta, "+1d", false, "+1d"),
            datedFor(marta, "+1w", true, "+1d"),
            datedFor(slides, "+1d", true, "+1d"),
            datedFor("make today's meeting note from the template", "today", true, "today")
        )

        assertEquals(
            listOf("2026-12-12", "2026-12-12", null, null, null),
            dated
        )
    }

    @Test
    fun `a note from a template for a day with no year long past is dated the next one`() = runTest {
        assertEquals(
            "2027-01-15",
            datedFor("make a meeting note for January 15 from the template", "01-15", true, "01-15")
        )
    }

    @Test
    fun `a note from a template for a month or a week is given no day of it`() = runTest {
        val task = "make the budget note for January from the template"

        assertEquals(
            listOf(null, null, null),
            listOf(
                datedFor(task, "--01", true, "--01"),
                datedFor(task, "+1week", true, "+1week"),
                datedFor(task, "2027-01-01", true, "--01")
            )
        )
    }

    // The DUE of the turn's note from the template, the date tool called with [code] before or after it, when the
    // request is read to name [asked].
    private suspend fun datedFor(task: String, code: String, isDateFirst: Boolean, asked: String): String? {
        val context = ToolContext(
            VAULT,
            NOTES.map { entry(it) },
            TurnTask(task),
            null,
            CalendarDate(2026, 12, 11),
            reading = Asked("", emptySet(), days = listOf(asked)),
            words = SaidWords(WordsQuestions.NEW_NOTE to listOf("the template"))
        )

        val date = ToolCall(
            DateTool.NAME,
            mapOf(DateTool.DAY to code)
        )

        val note = ToolCall(
            ChangeTools.createNote.name,
            mapOf("title" to "Call with Marta", "template" to "Templates/Meeting")
        )

        if (isDateFirst) DateTool().run(date, context)
        ChangeTools.createNote.run(note, context)
        if (!isDateFirst) DateTool().run(date, context)

        // A task due the day read: "send the slides tomorrow".
        if ("slides" in task) {
            ChangeTools.addTask.run(
                ToolCall(
                    ChangeTools.addTask.name,
                    mapOf("note" to "Home", "text" to "send the slides", "due" to "2026-12-12")
                ),
                context
            )
        }

        return TemplateNote
            .dated(changes = context.work.changes, context = context)
            .first { it.kind == ActionKind.CREATE_NOTE }[ActionField.DUE]
    }

    private companion object {
        val NOTES = listOf(
            "Templates/Meeting.md",
            "Templates/Daily.md",
            "Meetings/Design review.md",
            "Books/Dune.md",
            "Journal/Daily/2026-12-10.md",
            "Home.md"
        )
    }
}
