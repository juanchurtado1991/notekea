package app.notekea.core.common.figures

import app.notekea.core.common.time.CalendarDate

/** An ambiguous mark ("1.234") is read as figures of the same unit show; dates and times are not figures. */
internal class FigureReader(text: String) {
    private val parts = partsIn(text)
    private val mark = FigureValues.decimalMarkOf(parts.map { it.written })

    private val marks = parts
        .groupBy { it.unit }
        .mapValues { (_, own) -> FigureValues.decimalMarkOf(own.map { it.written }) }

    fun allIn(line: String): List<Figure> = partsIn(line).mapNotNull { figureOf(it) }

    fun wholeOf(cell: String): Figure? = FigureValues.wholePartOf(cell)?.let { figureOf(it) }

    private fun figureOf(part: FigurePart): Figure? {
        val decimal = marks[part.unit] ?: mark?.takeIf { it !in part.written }
        val size = FigureValues.valueOf(part.written, decimal) ?: return null

        return Figure(
            part.written,
            if (part.isNegative) -size else size,
            decimal == null && FigureValues.isTwoWay(part.written),
            part.range,
            part.unit
        )
    }

    // Non-figures are blanked with spaces so figures keep their positions.
    private fun partsIn(text: String): List<FigurePart> = FigureValues.partsIn(
        NO_FIGURES.fold(text) { left, pattern ->
            pattern.replace(left) { " ".repeat(it.value.length) }
        }
    )

    private companion object {
        val NO_FIGURES = listOf(CalendarDate.ISO_DAY, Regex("\\b\\d{1,2}:\\d{2}\\b"))
    }
}
