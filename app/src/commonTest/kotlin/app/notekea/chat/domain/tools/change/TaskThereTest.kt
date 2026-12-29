package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.model.SaidWords
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.replyOf
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.domain.understand.Asked
import app.notekea.chat.domain.understand.AskedChange
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.tasks.NoteTask
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A task added with the text of one the note has still to do is that one, told to the model with its line. */
class TaskThereTest {
    private val trip = entry(
        "Viagem.md",
        metadata = NoteMetadata.NONE.copy(
            tasks = listOf(
                NoteTask(0, 0, "Reservar o voo", false, date = CalendarDate.ofIso("2027-01-04")),
                NoteTask(0, 0, "Comprar o seguro", true),
                NoteTask(0, 0, "航空券を予約する", false)
            )
        )
    )

    // The turn on [task], read as one that asks for [changes].
    private fun contextOf(task: String, vararg changes: AskedChange = arrayOf(AskedChange.EDIT_TEXT)) =
        ToolContext(VAULT, listOf(trip), TurnTask(task), null, reading = Asked("", changes.toSet()))

    private suspend fun added(context: ToolContext, text: String, due: String = ""): String =
        replyOf(ChangeTools.addTask, context, "note" to "Viagem", "text" to text, "due" to due)

    // The conversations of 2026-12-27: "push the task two weeks" added it again, and a question of another note came.
    @Test
    fun `a task the note has still to do is told with its line, in any language, whatever its date`() = runTest {
        val context = contextOf("adia a tarefa de reservar o voo para 18 de janeiro")
        val told = added(context, "reservar o voo", "2027-01-18")

        assertEquals(
            listOf(
                "add_task: not added. Viagem has this task still to do: \"- [ ] Reservar o voo 📅 2027-01-04\". To " +
                    "change it, call change_line with that line; call add_task again only when the task asks for one " +
                    "more like it.",
                true,
                emptyList<PlannedStep>()
            ),
            listOf(
                told,
                added(contextOf("航空券を予約するを来週にして"), "航空券を予約する").startsWith("add_task: not added. Viagem has"),
                context.work.changes
            )
        )
    }

    // The conversations of 2026-12-27: told only that no task was asked for, the model gave up.
    @Test
    fun `the line there is told before that no task is asked for`() = runTest {
        val told = listOf("Reservar o voo", "Lavar o carro").map { text ->
            val context = ToolContext(
                VAULT,
                listOf(trip),
                TurnTask("passa reservar o voo para a semana que vem"),
                null,
                reading = Asked("", setOf(AskedChange.MOVE)),
                words = SaidWords()
            )

            added(context, text)
        }

        assertEquals(
            listOf(true, true),
            listOf("Viagem has this task still to do" in told[0], "asks for no task" in told[1])
        )
    }

    // The open conversations of 2026-12-28: "set find a flat for Friday" is read as a task to add, and was a second one.
    @Test
    fun `a task to add that is there with no day is told once, and one there with its day is added`() = runTest {
        val context = contextOf("航空券を予約するを金曜日に", AskedChange.ADD_TASK)
        val dated = contextOf("aggiungi: reservar o voo", AskedChange.ADD_TASK)

        val told = listOf(
            added(context, "航空券を予約する", "2027-01-01"),
            added(context, "航空券を予約する", "2027-01-01"),
            added(dated, "Reservar o voo", "2027-02-04")
        )

        assertEquals(
            listOf(true, false, false),
            told.map { "has this task still to do" in it }
        )
    }

    @Test
    fun `a task asked for, one done, one marked done now and one that only holds its words are added`() = runTest {
        val ticked = contextOf("reservar o voo está feito, e repete em fevereiro")
        val done = mapOf(ActionField.NOTE to "Viagem", ActionField.TEXT to "Reservar o voo")
        ticked.work.change(PlannedStep(ActionKind.COMPLETE_TASK, done))

        assertEquals(
            List(4) { true },
            listOf(
                added(contextOf("mais uma tarefa de reservar o voo", AskedChange.ADD_TASK), "Reservar o voo"),
                added(contextOf("comprar o seguro outra vez"), "Comprar o seguro"),
                added(ticked, "Reservar o voo", "2027-02-04"),
                added(contextOf("reservar o voo de volta"), "Reservar o voo de volta")
            ).map { it.startsWith("add_task: added") }
        )
    }
}
