package app.notekea.feature.chat.domain.tools.app

import app.notekea.core.common.time.CalendarDate
import app.notekea.feature.chat.domain.tools.ChatTool
import app.notekea.feature.chat.domain.tools.ToolArgument
import app.notekea.feature.chat.domain.tools.ToolCall
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.tools.ToolEffect
import app.notekea.feature.chat.domain.tools.ToolResult

class DateTool : ChatTool {
    override val name = NAME

    override val description =
        "a phrase that names a day, as tomorrow, next Friday, in 3 weeks or end of month; you get its date. " +
            "Never work a date out yourself."

    override val arguments = listOf(ToolArgument(PHRASE))
    override val effect = ToolEffect.READS

    override suspend fun targetOf(call: ToolCall, context: ToolContext): String = call.text(PHRASE)

    override suspend fun run(call: ToolCall, context: ToolContext): ToolResult {
        val phrase = call.text(PHRASE)

        val today = context.today ?: return ToolResult("date: today's date is not known here.")

        val date = context.phrases.whole(phrase, today)

        val now = DatePhrases.written(today)

        date?.let { context.work.date(phrase, it) }

        return if (date == null) {
            ToolResult("date \"$phrase\": I cannot tell which day that is. $FORMS Today is $now.")
        } else {
            ToolResult(
                "date \"$phrase\": ${DatePhrases.written(
                    date
                )}.${otherOf(date, phrase, context.phrases, today)} Today is $now."
            )
        }
    }

    private fun otherOf(
        date: CalendarDate,
        phrase: String,
        phrases: DatePhrases,
        today: CalendarDate
    ): String {
        val other = YearlessDay(phrases).otherOf(date, phrase, today) ?: return ""
        val which = if (other > today) NEXT_ONE else LAST_ONE
        return " $which ${DatePhrases.written(other)}."
    }

    companion object {
        const val NAME = "date"
        const val PHRASE = "phrase"
        private const val FORMS =
            "Give one it reads whole: 2026-12-06, tomorrow, next Friday, in 3 weeks, 3 days after 2026-12-06, end of " +
                "month."
        private const val NEXT_ONE = "The next one is"
        private const val LAST_ONE = "The last one was"
    }
}
