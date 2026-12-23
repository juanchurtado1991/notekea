package app.notekea.chat.domain.tools.app

import app.notekea.chat.domain.tools.ChatTool
import app.notekea.chat.domain.tools.ToolArgument
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.ToolEffect
import app.notekea.chat.domain.tools.ToolResult
import app.notekea.core.domain.time.CalendarDate

/**
 * The days between two days, counted by the app; each is a date as the notes write it (2026-12-06) or a phrase
 * [DatePhrases] reads.
 */
class DaysTool : ChatTool {
    override val name = NAME

    override val description =
        "the days between two days: ${FigureReason.TEXT}, from and to, each a date (2026-12-06) or a phrase (today, " +
            "next Friday); you " +
            "get how many days apart they are. Never count days yourself."

    override val arguments = listOf(
        ToolArgument(FigureReason.WHY, isReason = true),
        ToolArgument(FROM),
        ToolArgument(TO)
    )

    override val effect = ToolEffect.READS

    override suspend fun targetOf(
        call: ToolCall,
        context: ToolContext
    ): String = "${call.text(FROM)} to ${call.text(TO)}"

    override suspend fun run(call: ToolCall, context: ToolContext): ToolResult {
        val today = context.today ?: return ToolResult("days: today's date is not known here.")

        val from = call.text(FROM)
        val to = call.text(TO)

        val end = YearlessDay.aheadOf(to, today)
        val start = YearlessDay.startOf(from, end ?: today, today)

        if (start == null || end == null) {
            val unread = listOfNotNull(
                from.takeIf { start == null },
                to.takeIf { end == null }
            ).joinToString()

            return ToolResult("days: I cannot tell which day $unread is. Write it as 2026-12-06.")
        }

        val days = end.epochDay - start.epochDay
        val shown = "${DatePhrases.written(start)} to ${DatePhrases.written(end)}"

        // The answer is written from this alone: it says which day today is, or "days until the ledger cutover" is
        // answered "the notes do not hold today's date"; and when a day of an earlier year next comes round, or a
        // birthday written with its year of birth is counted from that year.
        val others = listOf(start to from, end to to).joinToString("") { (day, phrase) ->
            otherOf(day, phrase, today)
        }

        val said = "Today is ${DatePhrases.written(today)}.$others"

        return ToolResult("days: $days days from $shown. $said")
    }

    // The same day of another year, when [phrase] may mean it: when a past one comes round, or the last one of a day to
    // come read in a year not this one, or closer to today.
    private fun otherOf(day: CalendarDate, phrase: String, today: CalendarDate): String {
        val isYearless = YearlessDay.isYearless(day, phrase)
        val isRound = day.year < today.year || (isYearless && day < today)
        val isLast = isYearless && (day.year > today.year || YearlessDay.closerOf(day, phrase, today) != null)

        return when {
            isRound -> roundOf(day, today)
            isLast -> lastOf(day, today)
            else -> ""
        }
    }

    private fun lastOf(date: CalendarDate, today: CalendarDate): String {
        val last = date.plusMonths(-CalendarDate.MONTHS.toLong())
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

        return " ${date.iso} comes round again on ${DatePhrases.written(next)}, in $days days."
    }

    companion object {
        const val NAME = "days"
        const val FROM = "from"
        const val TO = "to"
    }
}
