package app.notekea.chat.domain.tools.lookup

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionRunner
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.actions.FoundRow
import app.notekea.chat.domain.tools.ChatTool
import app.notekea.chat.domain.tools.ToolArgument
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.ToolEffect
import app.notekea.chat.domain.tools.ToolResult
import app.notekea.chat.domain.tools.app.DayCode
import app.notekea.chat.domain.tools.app.YearlessDay
import app.notekea.core.domain.time.CalendarDate

/** The vault's open tasks with when each is due and the day it writes; only those due between two days, if given. */
class TasksTool(actionRunner: ActionRunner) : ChatTool {
    private val foundRows = FoundRows(actionRunner)

    override val name = NAME

    override val description =
        "the open tasks of the vault, each with when it is due and its date: look here for what is late, " +
            "overdue, due or next. from and to, both optional, keep only the tasks dated between them."

    override val arguments = listOf(
        ToolArgument(FROM, false, isDay = true),
        ToolArgument(TO, false, isDay = true)
    )

    override val effect = ToolEffect.READS

    override suspend fun targetOf(
        call: ToolCall,
        context: ToolContext
    ): String = listOf(call.text(FROM), call.text(TO))
        .filter { it.isNotEmpty() }
        .joinToString(" to ")

    override suspend fun run(call: ToolCall, context: ToolContext): ToolResult {
        // A range only when the request names a day or a period: "q tareas tengo pendientes?" gets none, even when
        // the model gives one, or every task with no date is left out.
        // Of the newest message alone: "y las demás?" after "what's due next week?" names no week of its own.
        val isRanged = context.reading?.time != ""

        val written = listOf(call.text(FROM), call.text(TO)).map { day ->
            day.takeIf { isRanged }.orEmpty()
        }

        val days = daysOf(written.first(), written.last(), context.today)

        // A day that is not read ("someday") is said, not left out without a word with every task coming back.
        val unread = written.filterIndexed { at, day ->
            day.isNotEmpty() && days[at] == null
        }

        if (unread.isNotEmpty()) {
            return ToolResult("tasks: ${DayCode.unread(unread.joinToString())}")
        }

        val (asked, to) = days

        // From today is from now on: a late task is still open, so it is kept too, or "tengo algo pendiente con
        // fecha?" asked from today keeps none and the late ones are answered as none.
        val from = asked?.takeIf { it != context.today }

        // "What tasks do I have pending?" asked with a year from today would hide the late ones and those with no date:
        // a range that keeps none says so, then lists all.
        val range = written.filter { it.isNotEmpty() }.joinToString(" to ")

        return foundRows.of(
            ActionStep(ActionKind.SHOW_TASKS, request = OPEN),
            context,
            { row ->
                val isFrom = from == null || row.date?.let { it >= from } == true
                val isTo = to == null || row.date?.let { it <= to } == true
                isFrom && isTo
            },
            "No open task is dated $range. Every open task of the vault:".takeIf {
                range.isNotEmpty()
            },
            { rows -> leftOutOf(rows) }
        )
    }

    // Which the range left out, told apart: "16 left out, dated outside it or with no date" sends a model looking for
    // dated tasks when all 16 have no date.
    private fun leftOutOf(rows: List<FoundRow>): String {
        val undated = rows.count { it.date == null }

        val tasks = if (undated == 1) "task" else "tasks"

        return "(Left out: $undated open $tasks with no date, ${rows.size - undated} dated outside it. Tasks " +
            "with no from or to lists every one.)"
    }

    // The first day [from] names and the last [to] does: "next week" is both, from its Monday to its Sunday.
    private fun daysOf(from: String, to: String, today: CalendarDate?): List<CalendarDate?> {
        if (today == null) {
            return listOf(DayCode.of(from, null)?.first, DayCode.of(to, null)?.last)
        }

        val end = YearlessDay.aheadOf(to, today)?.last

        val start = if (end == null) {
            YearlessDay.aheadOf(from, today)?.first
        } else {
            YearlessDay.startOf(from, end, today)?.first
        }

        return listOf(start, end)
    }

    companion object {
        const val NAME = "tasks"

        // What the listing's heading says it was asked: `tasks "open"`, which an answer citing it is cleaned of.
        private const val OPEN = "open"
        private const val FROM = "from"
        private const val TO = "to"
    }
}
