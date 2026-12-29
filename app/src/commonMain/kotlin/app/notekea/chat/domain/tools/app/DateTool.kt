package app.notekea.chat.domain.tools.app

import app.notekea.chat.domain.tools.ChatTool
import app.notekea.chat.domain.tools.ToolArgument
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.ToolEffect
import app.notekea.chat.domain.tools.ToolResult
import app.notekea.core.domain.time.CalendarDate

/** The day a phrase of the request names, counted by the app rather than guessed by the model. */
class DateTool : ChatTool {
    override val name = NAME

    override val description =
        "a phrase that names a day, as tomorrow, next Friday, in 3 weeks or end of month; you get its date. " +
            "Never work a date out yourself."

    override val arguments = listOf(ToolArgument(PHRASE))
    override val effect = ToolEffect.READS

    override suspend fun targetOf(
        call: ToolCall,
        context: ToolContext
    ): String = call.text(PHRASE)

    override suspend fun run(call: ToolCall, context: ToolContext): ToolResult {
        val phrase = call.text(PHRASE)

        val today = context.today ?: return ToolResult("date: today's date is not known here.")

        val date = DatePhrases.whole(phrase, today)

        val now = DatePhrases.written(today)

        date?.let { context.work.date(phrase, it) }

        return if (date == null) {
            ToolResult("date \"$phrase\": I cannot tell which day that is. $FORMS Today is $now.")
        } else {
            ToolResult("date \"$phrase\": ${DatePhrases.written(date)}.${closerOf(date, phrase, today)} Today is $now.")
        }
    }

    // "January 15" said in December may be the last one or the one to come: both are told.
    private fun closerOf(date: CalendarDate, phrase: String, today: CalendarDate): String {
        val closer = YearlessDay.closerOf(date, phrase, today) ?: return ""
        val which = if (closer > today) NEXT_ONE else LAST_ONE
        return " $which ${DatePhrases.written(closer)}."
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
