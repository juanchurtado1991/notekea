package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.model.SaidWords
import app.notekea.chat.domain.model.WordsQuestions
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.app.DateTool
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
            openNote = null,
            words = SaidWords(
                WordsQuestions.NEW_NOTE to listOf(if ("template" in task) "template" else "")
            )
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
                    vaultPath = VAULT,
                    notes = NOTES.map { entry(path = it) },
                    task = "new meeting note for a call with Marta about the sidebar, use my meeting template",
                    openNote = null,
                    words = SaidWords(WordsQuestions.NEW_NOTE to listOf("my meeting template"))
                )

                ChangeTools.createNote.run(
                    call = ToolCall(
                        name = ChangeTools.createNote.name,
                        arguments = mapOf("title" to "Call with Marta", "template" to "Templates/Meeting")
                    ),
                    context = context
                )

                val again = PlannedStep(
                    kind = ActionKind.WRITE_FROM_NOTES,
                    fields = mapOf(ActionField.TITLE to title) +
                        listOfNotNull(
                            folder?.let {
                                ActionField.FOLDER to it
                            }
                        ),
                    notes = listOf("Meetings/Design review")
                )

                TemplateNote.of(
                    step = again,
                    context = context,
                    isAsked = true
                )[ActionField.TEMPLATE]
            }

            assertEquals(
                expected = listOf("Templates/Meeting", null, null),
                actual = kept
            )
        }

    // Held-out 20 (2026-12-12): "my call w marta tomorrow" made from the template was dated today. The day is the
    // one the date tool read from the person's words, whichever was called first; a phrase they did not write, a day
    // a task is due, or today leave it now.
    @Test
    fun `a note from a template is dated the day the date tool read from the person's words`() =
        runTest {
            val marta = "make a meeting note for my call w marta tomorrow, use the template"

            val slides =
                "make a meeting note from the template and add a task: send the slides tomorrow"

            val dated = listOf(
                Triple(marta, "tomorrow", true),
                Triple(marta, "tomorrow", false),
                Triple(marta, "next week", true),
                Triple(slides, "tomorrow", true),
                Triple("make today's meeting note from the template", "today", true)
            ).map { (task, phrase, isDateFirst) ->
                datedFor(task = task, phrase = phrase, isDateFirst = isDateFirst)
            }

            assertEquals(
                expected = listOf("2026-12-12", "2026-12-12", null, null, null),
                actual = dated
            )
        }

    // The DUE of the turn's note from the template, the date tool called with [phrase] before or after it.
    private suspend fun datedFor(task: String, phrase: String, isDateFirst: Boolean): String? {
        val context = ToolContext(
            vaultPath = VAULT,
            notes = NOTES.map { entry(path = it) },
            task = task,
            openNote = null,
            today = CalendarDate(year = 2026, month = 12, day = 11),
            words = SaidWords(WordsQuestions.NEW_NOTE to listOf("the template"))
        )

        val date = ToolCall(
            name = DateTool.NAME,
            arguments = mapOf(DateTool.PHRASE to phrase)
        )

        val note = ToolCall(
            name = ChangeTools.createNote.name,
            arguments = mapOf("title" to "Call with Marta", "template" to "Templates/Meeting")
        )

        if (isDateFirst) DateTool().run(call = date, context = context)
        ChangeTools.createNote.run(call = note, context = context)
        if (!isDateFirst) DateTool().run(call = date, context = context)

        // A task due the day read: "send the slides tomorrow".
        if ("slides" in task) {
            ChangeTools.addTask.run(
                call = ToolCall(
                    name = ChangeTools.addTask.name,
                    arguments = mapOf("note" to "Home", "text" to "send the slides", "due" to "2026-12-12")
                ),
                context = context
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
