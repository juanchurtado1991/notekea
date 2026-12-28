package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.FoundNotes
import app.notekea.chat.domain.actions.FoundRow
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.domain.understand.Asked
import app.notekea.chat.domain.understand.AskedChange
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.tasks.NoteTask
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A task added gets no due day unless the person names one, or the line it is taken from does. */
class UnaskedDueTest {
    private val task = PlannedStep(
        ActionKind.ADD_TASK,
        mapOf(
            ActionField.NOTE to "Meetings/1-1",
            ActionField.TEXT to "Ask about the demo video",
            ActionField.DUE to "2026-12-13"
        )
    )

    // The due day left to [task] when the request names a day in the words [time] and the turn read [read].
    private fun dueOf(task: PlannedStep, time: String = "", read: List<String> = emptyList()): String? =
        UnaskedDue(time, read, TODAY).of(task)[ActionField.DUE]

    private fun taskOf(text: String, due: String) = PlannedStep(
        ActionKind.ADD_TASK,
        mapOf(ActionField.NOTE to "Meetings/1-1", ActionField.TEXT to text, ActionField.DUE to due)
    )

    // "añade a mi nota 1-1: Ask about the demo video", then "ponlo también en la otra", names no day; "add to my 1-1
    // note: ask about the demo video, today please" names one, read as "today".
    @Test
    fun `a due day the request never names is left out, one it names is kept`() {
        assertEquals(listOf(null, "2026-12-13"), listOf("", "today").map { dueOf(task, it) })
    }

    // The measurement of 2026-12-27: a task for a trip took the day the trip starts, which its note writes.
    @Test
    fun `a day read beside another thing is no due day of a task, in any language`() {
        val notes = listOf(
            taskOf("book the ferry to Skye", "2027-05-08") to "start: 2027-05-08\nend: 2027-05-15\n- [ ] pack boots",
            taskOf("reservar o barco para Capri", "2027-05-08") to "Partida: 8 de maio\nO barco para Capri sai cedo",
            taskOf("船を予約する", "2027-05-08") to "出発 5月8日\n- [ ] 船を予約する"
        )

        assertEquals(listOf(null, null, null), notes.map { (task, note) -> dueOf(task, read = listOf(note)) })
    }

    // "Add the tasks of the kickoff with their dates": the line of a task gives its day.
    @Test
    fun `the day the task's own line writes is kept, in any language`() {
        val lines = listOf(
            taskOf("Print the badges", "2027-01-15") to "- Print the badges by January 15",
            taskOf("Halle mieten", "2027-04-15") to "| Halle mieten | Jonas | 15. April |",
            taskOf("船を予約する", "2027-05-08") to "- [ ] 船を予約する 5月8日",
            taskOf("Pagar o hotel", "2027-02-03") to "- [ ] Pagar o hotel 📅 2027-02-03"
        )

        assertEquals(
            lines.map { (task, _) -> task[ActionField.DUE] },
            lines.map { (task, line) -> dueOf(task, read = listOf("# 1-1\n\n$line")) }
        )
    }

    // A task the tasks tool listed has its day apart from its text.
    @Test
    fun `a task listed with its day keeps it`() = runTest {
        val turn = contextOf("copy that task to my 1-1 note")
        val copied = taskOf("Renew the passport", "2026-12-20")

        val row = FoundRow(
            RelativePath("Papers.md"),
            listOf("Renew the passport"),
            date = CalendarDate(2026, 12, 20)
        )

        val before = UnaskedDue.settled(copied, turn)[ActionField.DUE]
        turn.tables += FoundNotes(rows = listOf(row), isTasks = true)

        assertEquals(
            listOf(null, "2026-12-20"),
            listOf(before, UnaskedDue.settled(copied, turn)[ActionField.DUE])
        )
    }

    // The measurement of 2026-12-27: the answer before said the day the chat had made up, and proved it. "Add those
    // tasks with their dates" goes by the tasks themselves.
    @Test
    fun `what the chat said gives a task no day, its own line in the vault and the person's message do`() = runTest {
        val task = taskOf("Reservar o barco", "2027-05-08")
        val line = "Reservar o barco até 2027-05-08"
        val written = NoteTask(0, 0, "Reservar o barco", false, date = CalendarDate(2027, 5, 8))
        val trip = entry("Viagem.md", metadata = NoteMetadata.NONE.copy(tasks = listOf(written)))

        val turns = listOf(
            contextOf("na outra", lastAnswer = line),
            contextOf("na outra", said = listOf(line)),
            contextOf("na outra", notes = listOf(trip))
        )

        assertEquals(
            listOf(null, "2027-05-08", "2027-05-08"),
            turns.map { UnaskedDue.settled(task, it)[ActionField.DUE] }
        )
    }

    @Test
    fun `a day left out is told, but today when nothing read writes it`() {
        val steps = listOf(task, taskOf("reservar o barco", "2027-05-08"))

        assertEquals(
            listOf(listOf("2027-05-08"), listOf("2026-12-13", "2027-05-08"), emptyList()),
            listOf(
                UnaskedDue("", listOf("Partida: 8 de maio"), TODAY),
                UnaskedDue("", listOf("Auftakt am 13. Dezember"), TODAY),
                UnaskedDue("hoje", emptyList(), TODAY)
            ).map { due -> steps.mapNotNull { due.toldOf(it) } }
        )
    }

    // Practice 10 (2026-12-15): in December, "before march 1" was due nine months ago.
    @Test
    fun `a day long past named without its year is the next one, a late or a written one stands`() {
        // The words of "add a task to call Marta before march 1", and so on, that name its day.
        val requests = listOf(
            "before march 1" to "2026-03-01",
            "before march 1, 2026" to "2026-03-01",
            "it was due november 30" to "2026-11-30",
            "before december 20" to "2026-12-20"
        )

        assertEquals(
            listOf("2027-03-01", "2026-03-01", "2026-11-30", "2026-12-20"),
            requests.map { (request, due) ->
                dueOf(task.copy(fields = task.fields + (ActionField.DUE to due)), request)
            }
        )
    }

    // Step 9 of the review of 2026-12-19: the month is looked for in the words that name the day, read once with the
    // request, not anywhere in it. "add the March report task for friday" with a day of March written by the model
    // keeps it: the request's day is Friday.
    @Test
    fun `a month the request names apart from its day moves nothing`() {
        val march = task.copy(fields = task.fields + (ActionField.DUE to "2026-03-01"))

        assertEquals(
            listOf("2026-03-01", "2027-03-01"),
            listOf("for friday", "for march 1").map { dueOf(march, it) }
        )
    }

    // A turn whose request was read, and names no day.
    private fun contextOf(
        task: String,
        notes: List<NoteEntry> = emptyList(),
        lastAnswer: String? = null,
        said: List<String> = emptyList()
    ) = ToolContext(
        VAULT,
        notes,
        TurnTask(task),
        null,
        TODAY,
        lastAnswer = lastAnswer,
        said = said,
        reading = Asked("", setOf(AskedChange.ADD_TASK))
    )

    private companion object {
        val TODAY = CalendarDate(2026, 12, 13)
    }
}
