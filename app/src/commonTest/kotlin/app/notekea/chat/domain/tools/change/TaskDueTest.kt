package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.app.DayCode
import app.notekea.chat.domain.tools.replyOf
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.domain.understand.Asked
import app.notekea.chat.domain.understand.AskedChange
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** A task's due day, given as a code, is the date the app counts from it. */
class TaskDueTest {
    private val context = ToolContext(
        VAULT,
        listOf(entry("Home.md")),
        TurnTask("adicione a tarefa pagar a luz em Home"),
        null,
        CalendarDate(2026, 12, 22)
    )

    private suspend fun added(due: String): String = replyOf(
        ChangeTools.addTask,
        context,
        "note" to "Home",
        "text" to "pagar a luz $due",
        "due" to due
    )

    @Test
    fun `a due day is the date its code names, the last one of a month, and none when left empty`() = runTest {
        listOf("+1d", "fri", "01-15", "month", "").forEach { added(it) }

        assertEquals(
            listOf("2026-12-23", "2026-12-25", "2027-01-15", "2026-12-31", null),
            context.work.changes.map { it[ActionField.DUE] }
        )
    }

    @Test
    fun `a due day in words adds no task and is answered with the form to use`() = runTest {
        val said = added("amanhã")

        assertTrue(DayCode.HOW in said)
        assertEquals(emptyList(), context.work.changes)
    }

    // The suites of 2026-12-24: the card had no day, and its line, written after, said the task was due today.
    @Test
    fun `a day the request does not name is out of the proposal the model reads, and it is told so`() = runTest {
        val untimed = ToolContext(
            VAULT,
            listOf(entry("Home.md")),
            TurnTask("agrega una tarea a Home: comprar los billetes"),
            null,
            CalendarDate(2026, 12, 22),
            reading = Asked("", setOf(AskedChange.ADD_TASK))
        )

        val said = replyOf(
            ChangeTools.addTask,
            untimed,
            "note" to "Home",
            "text" to "comprar los billetes",
            "due" to "today"
        )

        assertEquals(null, untimed.work.changes.single()[ActionField.DUE])
        assertFalse("2026-12-22" in said)
        assertTrue("no due day" in said)
    }
}
