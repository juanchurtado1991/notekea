package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.app.DayCode
import app.notekea.chat.domain.tools.replyOf
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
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
}
