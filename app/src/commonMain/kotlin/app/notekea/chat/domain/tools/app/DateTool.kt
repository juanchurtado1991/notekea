package app.notekea.chat.domain.tools.app

import app.notekea.chat.domain.tools.ChatTool
import app.notekea.chat.domain.tools.ToolArgument
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.ToolEffect
import app.notekea.chat.domain.tools.ToolResult
import app.notekea.core.domain.time.CalendarDate

/** The date of a day the request names, counted by the app rather than guessed by the model. */
class DateTool : ChatTool {
    override val name = NAME

    override val description =
        "the date of a day the task names (tomorrow, next Friday, in 3 weeks, end of month). Never work a date out " +
            "yourself."

    override val arguments = listOf(ToolArgument(DAY, isDay = true))
    override val effect = ToolEffect.READS

    override suspend fun targetOf(
        call: ToolCall,
        context: ToolContext
    ): String = call.text(DAY).let { code ->
        context.today?.let { YearlessDay.of(code, it) }?.iso ?: code
    }

    override suspend fun run(call: ToolCall, context: ToolContext): ToolResult {
        val code = call.text(DAY)

        val today = context.today ?: return ToolResult("date: today's date is not known here.")

        val span = YearlessDay.of(code, today)
        val now = "Today is ${DayCode.written(today)}."

        if (span == null) return ToolResult("date \"$code\": ${DayCode.unread(code)} $now")

        YearlessDay.aheadOf(code, today)?.day?.let { context.work.date(it) }

        return ToolResult("date \"$code\": ${span.written()}. $now")
    }

    companion object {
        const val NAME = "date"
        const val DAY = "day"
    }
}
