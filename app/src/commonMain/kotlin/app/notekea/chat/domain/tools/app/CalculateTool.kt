package app.notekea.chat.domain.tools.app

import app.notekea.chat.domain.tools.ChatTool
import app.notekea.chat.domain.tools.ToolArgument
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.ToolEffect
import app.notekea.chat.domain.tools.ToolResult
import app.notekea.core.domain.figures.Figure
import app.notekea.core.domain.figures.FigureReader
import app.notekea.core.domain.figures.FigureValues
import kotlin.math.abs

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

        val copied = copiedIn(expression, context.reads.texts)

        val value = Arithmetic.valueOf(expression, copied)
            ?: return ToolResult(
                "calculate \"$expression\": not arithmetic I can do. Write only numbers and " +
                    "+ - * / ( ), with no words or units."
            )

        val worked = "calculate: $expression = ${Arithmetic.written(value)}"
        val unclear = FigureSum.unclearOf(copied)?.let { "\n$it." }.orEmpty()
        return ToolResult(worked + unclear, worked = worked)
    }

    // The figures of [expression] that may be read two ways and a note read writes ("1.234"), as that note reads them.
    // Any other is the model's own, written as the tool's description writes its figures.
    private fun copiedIn(expression: String, texts: List<String>): List<Figure> {
        val twoWay = FigureValues.writtenIn(expression).filter { FigureValues.isTwoWay(it) }.distinct()
        if (twoWay.isEmpty()) return emptyList()

        val noted = texts.flatMap { FigureReader(it).allIn(it) }
        return twoWay.mapNotNull { written -> agreedOf(noted.filter { it.written == written }) }
    }

    // One figure as the notes that write it read it: unclear when none of them tells, or two tell otherwise.
    private fun agreedOf(noted: List<Figure>): Figure? {
        val clear = noted.filterNot { it.isUnclear }.distinctBy { abs(it.value) }
        return clear.singleOrNull() ?: noted.firstOrNull()?.copy(isUnclear = true)
    }

    companion object {
        const val NAME = "calculate"
        const val EXPRESSION = "expression"

        private val DATE = Regex("\\d{4}-\\d{1,2}-\\d{1,2}")
    }
}
