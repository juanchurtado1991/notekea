package app.notekea.feature.chat.domain.tools.lookup

import app.notekea.core.common.time.CalendarDate
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionRunner
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.actions.FoundRow
import app.notekea.feature.chat.domain.tools.ChatTool
import app.notekea.feature.chat.domain.tools.ToolArgument
import app.notekea.feature.chat.domain.tools.ToolCall
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.tools.ToolEffect
import app.notekea.feature.chat.domain.tools.ToolResult
import app.notekea.feature.chat.domain.tools.app.YearlessDay

class TasksTool(actionRunner: ActionRunner) : ChatTool {
    private val foundRows = FoundRows(actionRunner)

    override val name = NAME

    override val description =
        "the open tasks of the vault, each with when it is due and its date: look here for what is late, " +
            "overdue, due or next. from and to (2027-01-01), both optional, keep only the tasks dated between them."

    override val arguments = listOf(ToolArgument(FROM, false), ToolArgument(TO, false))

    override val effect = ToolEffect.READS

    override suspend fun targetOf(call: ToolCall, context: ToolContext): String = listOf(call.text(FROM), call.text(TO))
        .filter { it.isNotEmpty() }
        .joinToString(" to ")

    override suspend fun run(call: ToolCall, context: ToolContext): ToolResult {
        val isRanged = context.reading?.time != ""

        val written = listOf(call.text(FROM), call.text(TO)).map { day ->
            day.takeIf { isRanged }.orEmpty()
        }

        val days = daysOf(written.first(), written.last(), context)

        val unread = written.filterIndexed { at, day ->
            day.isNotEmpty() && days[at] == null
        }

        if (unread.isNotEmpty()) {
            return ToolResult("tasks: I cannot tell which day ${unread.joinToString()} is. Write it as 2026-12-06.")
        }

        val (asked, to) = days

        // A range from today drops the start, so late tasks, still open, are kept.
        val from = asked?.takeIf { it != context.today }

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

    private fun leftOutOf(rows: List<FoundRow>): String {
        val undated = rows.count { it.date == null }

        val tasks = if (undated == 1) "task" else "tasks"

        return "(Left out: $undated open $tasks with no date, ${rows.size - undated} dated outside it. Tasks " +
            "with no from or to lists every one.)"
    }

    private fun daysOf(from: String, to: String, context: ToolContext): List<CalendarDate?> {
        val phrases = context.phrases
        val yearless = YearlessDay(phrases)
        val today = context.today ?: return listOf(from, to).map { phrases.whole(it, null) }

        val end = yearless.aheadOf(to, today)

        val start = if (end == null) {
            yearless.aheadOf(from, today)
        } else {
            yearless.startOf(from, end, today)
        }

        return listOf(
            start?.let { phrases.weekOf(from, it, today)?.start ?: it },
            end?.let { phrases.weekOf(to, it, today)?.endInclusive ?: it }
        )
    }

    companion object {
        const val NAME = "tasks"

        private const val OPEN = "open"
        private const val FROM = "from"
        private const val TO = "to"
    }
}
