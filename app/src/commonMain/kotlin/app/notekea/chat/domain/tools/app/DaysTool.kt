package app.notekea.chat.domain.tools.app

import app.notekea.chat.domain.tools.ChatTool
import app.notekea.chat.domain.tools.ToolArgument
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.ToolEffect
import app.notekea.chat.domain.tools.ToolResult
import app.notekea.core.domain.time.CalendarDate

/** The days between two days, each a [DayCode], counted by the app. */
class DaysTool : ChatTool {
    override val name = NAME

    override val description = "the days between two days: ${FigureReason.TEXT}, from and to, each one day; you " +
        "get how many days apart they are. Never count days yourself."

    override val arguments = listOf(
        ToolArgument(FigureReason.WHY, isReason = true),
        ToolArgument(FROM, isDay = true),
        ToolArgument(TO, isDay = true)
    )

    override val effect = ToolEffect.READS

    override suspend fun targetOf(
        call: ToolCall,
        context: ToolContext
    ): String {
        val codes = listOf(call.text(FROM), call.text(TO))
        val spans = context.today?.let { spansOf(codes.first(), codes.last(), it) }.orEmpty()

        return codes
            .mapIndexed { at, code -> spans.getOrNull(at)?.iso ?: code }
            .joinToString(" – ")
    }

    override suspend fun run(call: ToolCall, context: ToolContext): ToolResult {
        val today = context.today ?: return ToolResult("days: today's date is not known here.")

        val from = call.text(FROM)
        val to = call.text(TO)

        val (startSpan, endSpan) = spansOf(from, to, today)
        val refused = refusalOf(from, startSpan) ?: refusalOf(to, endSpan)

        if (startSpan == null || endSpan == null || refused != null) return ToolResult("days: ${refused.orEmpty()}")

        val start = startSpan.first
        val end = endSpan.first
        val days = end.epochDay - start.epochDay
        val shown = "${startSpan.written()} to ${endSpan.written()}"

        // The answer is written from this alone: it says which day today is, or "days until the ledger cutover" is
        // answered "the notes do not hold today's date"; and when a day of an earlier year next comes round, or a
        // birthday written with its year of birth is counted from that year.
        val others = listOf(start to from, end to to).joinToString("") { (day, code) ->
            otherOf(day, code, today)
        }

        val said = "Today is ${DayCode.written(today)}.$others"

        return ToolResult("days: $days days from $shown. $said")
    }

    private fun spansOf(from: String, to: String, today: CalendarDate): List<DaySpan?> {
        val end = YearlessDay.aheadOf(to, today)
        return listOf(YearlessDay.startOf(from, end?.first ?: today, today), end)
    }

    // A month or a week is no one day to count from: its first and its last are said, for the model to give the one
    // meant.
    private fun refusalOf(code: String, span: DaySpan?): String? = when {
        span == null -> DayCode.unread(code)
        !span.isDay -> "$code is ${span.written()}: give the one day the task means."
        else -> null
    }

    // The same day of another year, when [code] may mean it: when a past one comes round, or the last one of a day to
    // come read in a year not this one, or closer to today.
    private fun otherOf(day: CalendarDate, code: String, today: CalendarDate): String {
        val isYearless = DayCode.isYearless(code)
        val isRound = day.year < today.year || (isYearless && day < today)
        val isLast = isYearless && (day.year > today.year || YearlessDay.closerOf(code, today) != null)

        return when {
            isRound -> roundOf(day, today)
            isLast -> lastOf(day, code, today)
            else -> ""
        }
    }

    private fun lastOf(date: CalendarDate, code: String, today: CalendarDate): String {
        val last = YearlessDay.startOf(code, date.plusDays(-1), today)?.first ?: return ""
        return " The last one, ${last.iso}, was ${today.epochDay - last.epochDay} days ago."
    }

    // When [date] next comes round from [today]: its month and day this year, or the next. A 29 February falls on 1
    // March in a year with none.
    private fun roundOf(date: CalendarDate, today: CalendarDate): String {
        val next = listOf(today.year, today.year + 1)
            .map { year ->
                val same = CalendarDate(year, date.month, date.day)

                if (same.isValid) {
                    same
                } else {
                    CalendarDate(
                        year,
                        date.month + 1,
                        1
                    )
                }
            }.first { it >= today }

        val days = next.epochDay - today.epochDay

        return " ${date.iso} comes round again on ${DayCode.written(next)}, in $days days."
    }

    companion object {
        const val NAME = "days"
        const val FROM = "from"
        const val TO = "to"
    }
}
