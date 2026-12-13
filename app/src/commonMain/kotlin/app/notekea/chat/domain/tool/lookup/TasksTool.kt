package app.notekea.chat.domain.tool.lookup

import app.notekea.chat.domain.plan.ActionKind
import app.notekea.chat.domain.plan.ActionRunner
import app.notekea.chat.domain.plan.ActionStep
import app.notekea.chat.domain.plan.FoundRow
import app.notekea.chat.domain.plan.PastedText
import app.notekea.chat.domain.tool.ChatTool
import app.notekea.chat.domain.tool.ToolArgument
import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.ToolContext
import app.notekea.chat.domain.tool.ToolEffect
import app.notekea.chat.domain.tool.ToolResult
import app.notekea.chat.domain.tool.app.DatePhrases
import app.notekea.core.domain.time.CalendarDate

/** The vault's open tasks with when each is due and the day it writes; only those due between two days, if given. */
class TasksTool(actionRunner: ActionRunner) : ChatTool {
    private val foundRows = FoundRows(actionRunner = actionRunner)

    override val name = NAME

    override val description =
        "the open tasks of the vault, each with when it is due and its date: look here for what is late, " +
            "overdue, due or next. from and to (2027-01-01), both optional, keep only the tasks dated between them."

    override val arguments = listOf(
        ToolArgument(name = FROM, isRequired = false),
        ToolArgument(name = TO, isRequired = false)
    )

    override val effect = ToolEffect.READS

    override fun targetOf(
        call: ToolCall,
        context: ToolContext
    ): String = listOf(call.text(name = FROM), call.text(name = TO))
        .filter { it.isNotEmpty() }
        .joinToString(separator = " to ")

    override suspend fun run(call: ToolCall, context: ToolContext): ToolResult {
        // A range only when the request names a day or a period: asked "q tareas tengo pendientes?", the 12B gave
        // one anyway, a year or today, and every task with no date was left out (suite3 27, batches 13 to 17o).
        val isRanged = DatePhrases.isTimeNamed(text = latestOf(request = context.task))

        val written = listOf(call.text(name = FROM), call.text(name = TO)).map { day ->
            day.takeIf { isRanged }.orEmpty()
        }

        val days = written.map { dayOf(written = it, context = context) }

        // The code review of 2026-11-22: a day that was not read ("next Friday") was left out
        // without a word, and every task came back.
        val unread = written.filterIndexed { at, day ->
            day.isNotEmpty() && days[at] == null
        }

        if (unread.isNotEmpty()) {
            return ToolResult(
                forModel = "tasks: I cannot tell which day ${unread.joinToString()} is. Write it as 2026-12-06."
            )
        }

        val (asked, to) = days

        // From today is from now on: a late task is still open, so it is kept too. "tengo algo pendiente con fecha?"
        // asked from 2026-12-12 kept none, and the two late ones were answered as none (batches 13 to 16).
        val from = asked?.takeIf { it != context.today }

        // "What tasks do I have pending?" asked with a year from today hid the late ones and those with no date, and
        // was answered "nothing found" (the user suite, 2026-12-08): a range that keeps none says so, then lists all.
        val range = written.filter { it.isNotEmpty() }.joinToString(separator = " to ")

        return foundRows.of(
            step = ActionStep(kind = ActionKind.SHOW_TASKS),
            context = context,
            keep = { row ->
                val isFrom = from == null || row.date?.let { it >= from } == true
                val isTo = to == null || row.date?.let { it <= to } == true
                isFrom && isTo
            },
            noneKept = "No open task is dated $range. Every open task of the vault:".takeIf {
                range.isNotEmpty()
            },
            leftOut = { rows -> leftOutOf(rows = rows) }
        )
    }

    // The person's last message of [request], without a file attached or a text pasted after it: "y las demás?"
    // after "what's due next week?" names no week of its own.
    private fun latestOf(request: String): String = request
        .substringBefore(delimiter = PastedText.ASKED_BACK)
        .split(PastedText.GOES_ON)
        .last()
        .substringBefore(delimiter = "\n\n")

    // Which the range left out, told apart: "16 left out, dated outside it or with no date" had the E4B and the 12B
    // at 4 bits look on for dated tasks (suite3 29, batch 17g), when all 16 had no date.
    private fun leftOutOf(rows: List<FoundRow>): String {
        val undated = rows.count { it.date == null }

        val tasks = if (undated == 1) "task" else "tasks"

        return "(Left out: $undated open $tasks with no date, ${rows.size - undated} dated outside it. Tasks " +
            "with no from or to lists every one.)"
    }

    // A day as the date tool reads it: written whole, or a phrase counted from today ("tomorrow").
    private fun dayOf(written: String, context: ToolContext): CalendarDate? = written
        .takeIf { it.isNotEmpty() }
        ?.let { DatePhrases.of(phrase = it, today = context.today) }

    companion object {
        const val NAME = "tasks"
        private const val FROM = "from"
        private const val TO = "to"
    }
}
