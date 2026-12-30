package app.notekea.feature.chat.domain.tools.change

import app.notekea.core.common.time.CalendarDate
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.PlannedStep
import app.notekea.feature.chat.domain.model.SaidWords
import app.notekea.feature.chat.domain.model.WordsQuestions
import app.notekea.feature.chat.domain.tools.ToolCall
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.tools.app.DateTool
import app.notekea.feature.chat.domain.turn.TurnTask
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class TemplateNoteTest {
    private suspend fun keptFor(task: String, notes: String = "Templates/Meeting\nMeetings/Design review"): List<Any?> {
        val context = ToolContext(
            VAULT,
            NOTES.map { entry(it) },
            TurnTask(task),
            null,
            words = SaidWords(WordsQuestions.NEW_NOTE to listOf(if ("template" in task) "template" else ""))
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

            val named = keptFor("summarize Dune for my call w marta, use the template", "Templates/Meeting\nBooks/Dune")

            val byFolder = keptFor(
                "summarize the notes in my Books folder, use the template",
                "Templates/Meeting\nBooks/Dune"
            )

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

            assertEquals(listOf("Templates/Meeting", null, null), kept)
        }

    @Test
    fun `a note from a template is dated the day the date tool read from the person's words`() = runTest {
        val marta = "make a meeting note for my call w marta tomorrow, use the template"

        val slides = "make a meeting note from the template and add a task: send the slides tomorrow"

        val dated = listOf(
            Triple(marta, "tomorrow", true),
            Triple(marta, "tomorrow", false),
            Triple(marta, "next week", true),
            Triple(slides, "tomorrow", true),
            Triple("make today's meeting note from the template", "today", true)
        ).map { (task, phrase, isDateFirst) ->
            datedFor(task, phrase, isDateFirst)
        }

        assertEquals(listOf("2026-12-12", "2026-12-12", null, null, null), dated)
    }

    @Test
    fun `a note from a template for a day with no year long past is dated the next one`() = runTest {
        assertEquals("2027-01-15", datedFor("make a meeting note for January 15 from the template", "January 15", true))
    }

    private suspend fun datedFor(task: String, phrase: String, isDateFirst: Boolean): String? {
        val context = ToolContext(
            VAULT,
            NOTES.map { entry(it) },
            TurnTask(task),
            null,
            CalendarDate(2026, 12, 11),
            words = SaidWords(WordsQuestions.NEW_NOTE to listOf("the template"))
        )

        val date = ToolCall(DateTool.NAME, mapOf(DateTool.PHRASE to phrase))

        val note = ToolCall(
            ChangeTools.createNote.name,
            mapOf("title" to "Call with Marta", "template" to "Templates/Meeting")
        )

        if (isDateFirst) DateTool().run(date, context)
        ChangeTools.createNote.run(note, context)
        if (!isDateFirst) DateTool().run(date, context)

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
