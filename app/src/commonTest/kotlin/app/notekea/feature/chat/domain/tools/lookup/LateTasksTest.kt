package app.notekea.feature.chat.domain.tools.lookup

import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.time.CalendarDate
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.feature.chat.domain.actions.FakeActionRunner
import app.notekea.feature.chat.domain.actions.FoundNotes
import app.notekea.feature.chat.domain.actions.FoundRow
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.tools.replyOf
import app.notekea.feature.chat.domain.turn.TurnTask
import app.notekea.feature.chat.domain.understand.Asked
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class LateTasksTest {
    private val runner = FakeActionRunner()
    private val today = CalendarDate(2026, 12, 12)

    @Test
    fun `tasks from today keep the late ones, tasks from another day do not`() = runTest {
        runner.found = FoundNotes(
            isTasks = true,
            rows = listOf(row("write the announcement", LATE), row("renew the passport", NEXT))
        )

        val fromToday = keptOf("2026-12-12")
        val fromJanuary = keptOf("2027-01-01")

        assertEquals(listOf(2, 1), listOf(fromToday, fromJanuary))
    }

    @Test
    fun `the open tasks a range leaves out are counted after those it keeps`() = runTest {
        runner.found = FoundNotes(
            isTasks = true,
            rows = listOf(
                row("write the announcement", LATE),
                row("renew the passport", NEXT),
                row("water the plants", null)
            )
        )

        val said = saidOf("2026-12-12", "2026-12-12")

        assertEquals(true, "(Left out: 1 open task with no date, 1 dated outside it." in said)
    }

    @Test
    fun `a range is kept only when the request names a day or a period`() = runTest {
        runner.found = FoundNotes(
            isTasks = true,
            rows = listOf(
                row("write the announcement", LATE),
                row("call the printer", WEEK_AHEAD),
                row("water the plants", null)
            )
        )

        val pending = saidOf(
            "2026-12-12",
            "2026-12-12",
            "q tareas tengo pendientes?",
            ""
        )

        val nextWeek = saidOf(
            "2026-12-14",
            "2026-12-20",
            "what is due next week?",
            "next week"
        )

        assertEquals(
            listOf(true, false),
            listOf(pending, nextWeek).map { said ->
                "water the plants" in said
            }
        )
    }

    @Test
    fun `a range of days with no year is the one to come`() = runTest {
        runner.found = FoundNotes(
            isTasks = true,
            rows = listOf(row("write the announcement", LATE), row("renew the passport", NEXT))
        )

        val february = saidOf("February 1", "February 28", "what is due in February?", "in February")
        val untilFebruary = saidOf("October 1", "February 28", "what is due by February?", "by February")

        assertEquals(
            listOf(listOf(false, true), listOf(true, true)),
            listOf(february, untilFebruary).map { said ->
                listOf("write the announcement" in said, "renew the passport" in said)
            }
        )
    }

    @Test
    fun `the week of a day is its seven days`() = runTest {
        val days = listOf(13, 14, 20, 21).map { CalendarDate(2026, 12, it) }
        runner.found = FoundNotes(isTasks = true, rows = days.map { row("task of the ${it.day}", it) })

        val kept = listOf("week of 2026-12-16", "la semana del 16 de diciembre").map { week ->
            val said = saidOf(week, week, "what is due that week?", week)
            days.map { it.day }.filter { "task of the $it" in said }
        }

        assertEquals(List(2) { listOf(14, 20) }, kept)
    }

    private suspend fun keptOf(from: String): Int {
        val said = saidOf(from, "2027-12-31")
        if (said.startsWith("No open task")) return 0
        return said.lines().count { it.startsWith("- ") }
    }

    private suspend fun saidOf(
        from: String,
        to: String,
        task: String = "tengo algo pendiente con fecha?",
        time: String = "con fecha"
    ): String {
        val context = ToolContext(
            VAULT,
            emptyList(),
            TurnTask(task),
            null,
            today,
            reading = Asked("", emptySet(), time = time)
        )

        return replyOf(TasksTool(runner), context, "from" to from, "to" to to)
    }

    private fun row(text: String, day: CalendarDate?) = FoundRow(
        RelativePath("Projects/Launch.md"),
        listOf(text),
        due = null,
        date = day
    )

    private companion object {
        val LATE = CalendarDate(2026, 10, 30)
        val NEXT = CalendarDate(2027, 2, 3)
        val WEEK_AHEAD = CalendarDate(2026, 12, 16)
    }
}
