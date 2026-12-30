package app.notekea.feature.chat.domain.tools.app

import app.notekea.core.common.figures.Figure
import app.notekea.core.common.figures.FigureReader
import app.notekea.core.common.figures.FigureValues
import app.notekea.feature.chat.domain.tools.ChatTool
import app.notekea.feature.chat.domain.tools.ToolArgument
import app.notekea.feature.chat.domain.tools.ToolCall
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.tools.ToolEffect
import app.notekea.feature.chat.domain.tools.ToolResult
import kotlin.math.abs

class CalculateTool : ChatTool {
    override val name = NAME

    override val description =
        "${FigureReason.TEXT}, then an arithmetic expression with the figures you read, as 4250 * 12 + 18 * 5 or 15% " +
            "of 240; you get " +
            "what it comes to. Never do sums yourself."

    override val arguments = listOf(ToolArgument(FigureReason.WHY, isReason = true), ToolArgument(EXPRESSION))
    override val effect = ToolEffect.READS

    override suspend fun targetOf(call: ToolCall, context: ToolContext): String = call.text(EXPRESSION)

    override suspend fun run(call: ToolCall, context: ToolContext): ToolResult {
        val expression = call.text(EXPRESSION)

        // A date is no number: "2027-03-01 - 2026-11-11" is not three subtractions.
        if (DATE.containsMatchIn(expression)) {
            return ToolResult(
                "calculate \"$expression\": a date is no number. Count the days between two dates " +
                    "with ${DaysTool.NAME}, then calculate with the days it gives."
            )
        }

        val copied = copiedIn(expression, context.reads.texts)

        val value = Arithmetic.valueOf(expression, copied)
            ?: return ToolResult(
                "calculate \"$expression\": not arithmetic I can do. Write only numbers and " +
                    "+ - * / ( ), with no words or units."
            )

        val worked = "calculate: $expression = ${Arithmetic.written(value)}"
        return ToolResult(worked, worked = worked, assumed = Arithmetic.assumedIn(copied))
    }

    private fun copiedIn(expression: String, texts: List<String>): List<Figure> {
        val twoWay = FigureValues.writtenIn(expression).filter { FigureValues.isTwoWay(it) }.distinct()
        if (twoWay.isEmpty()) return emptyList()

        val noted = texts.flatMap { FigureReader(it).allIn(it) }
        return twoWay.mapNotNull { written -> agreedOf(noted.filter { it.written == written }) }
    }

    private fun agreedOf(noted: List<Figure>): Figure? {
        val clear = noted.filterNot { it.isUnclear }.distinctBy { abs(it.value) }
        return clear.singleOrNull() ?: noted.firstOrNull()
    }

    companion object {
        const val NAME = "calculate"
        const val EXPRESSION = "expression"

        private val DATE = Regex("\\d{4}-\\d{1,2}-\\d{1,2}")
    }
}
