package app.notekea.chat.domain.tools.app

import app.notekea.chat.domain.tools.ChatTool
import app.notekea.chat.domain.tools.ToolArgument
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.ToolEffect
import app.notekea.chat.domain.tools.ToolResult

/** Lets the model compute an expression with the figures it read instead of making the result up. */
class CalculateTool : ChatTool {
    override val name = NAME

    override val description =
        "${FigureReason.TEXT}, then an arithmetic expression with the figures you read, as 4250 * 12 + 18 * 5 or 15% " +
            "of 240; you get " +
            "what it comes to. Never do sums yourself."

    override val arguments = listOf(
        ToolArgument(FigureReason.WHY, isReason = true),
        ToolArgument(EXPRESSION)
    )
    override val effect = ToolEffect.READS

    override suspend fun targetOf(
        call: ToolCall,
        context: ToolContext
    ): String = call.text(EXPRESSION)

    override suspend fun run(call: ToolCall, context: ToolContext): ToolResult {
        val expression = call.text(EXPRESSION)

        // A date is no number: "2027-03-01 - 2026-11-11" is not three subtractions.
        if (DATE.containsMatchIn(expression)) {
            return ToolResult(
                "calculate \"$expression\": a date is no number. Count the days between two dates " +
                    "with ${DaysTool.NAME}, then calculate with the days it gives."
            )
        }

        val value = Arithmetic.valueOf(expression)
            ?: return ToolResult(
                "calculate \"$expression\": not arithmetic I can do. Write only numbers and " +
                    "+ - * / ( ), with no words or units."
            )

        val worked = "calculate: $expression = ${Arithmetic.written(value)}"
        return ToolResult(worked, worked = worked)
    }

    companion object {
        const val NAME = "calculate"
        const val EXPRESSION = "expression"

        private val DATE = Regex("\\d{4}-\\d{1,2}-\\d{1,2}")
    }
}
