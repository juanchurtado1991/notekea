package app.notekea.core.domain.figures

import app.notekea.core.domain.time.CalendarDate

/**
 * Reads the figures of one text, a note's as a rule. A mark that may be for thousands or decimals ("1.234") is read as
 * the figures of its own unit show, the prices for a price: figures of another unit, "10.30" said of an hour, may
 * confirm its thousands and never make them decimals. A date and a time of the day are no figures.
 */
internal class FigureReader(text: String) {
    private val parts = partsIn(text)
    private val mark = FigureValues.decimalMarkOf(parts.map { it.written })

    private val marks = parts
        .groupBy { it.unit }
        .mapValues { (_, own) -> FigureValues.decimalMarkOf(own.map { it.written }) }

    fun allIn(line: String): List<Figure> = partsIn(line).mapNotNull { figureOf(it) }

    /** The figure [cell] is, with nothing else but its sign and its unit; null when it says more. */
    fun wholeOf(cell: String): Figure? = FigureValues.wholePartOf(cell)?.let { figureOf(it) }

    private fun figureOf(part: FigurePart): Figure? {
        val decimal = (marks[part.unit] ?: mark).takeIf { part.written.isEmpty() }
        val size = FigureValues.valueOf(part.written, decimal) ?: return null

        return Figure(
            part.written,
            if (part.isNegative) size else size,
            decimal == null && FigureValues.isTwoWay(part.written),
            part.range,
            part.unit
        )
    }

    // Each in its place in [text]: what is no figure is written over with spaces.
    private fun partsIn(text: String): List<FigurePart> = FigureValues.partsIn(
        NO_FIGURES.fold(text) { left, pattern ->
            pattern.replace(left) { " ".repeat(it.value.length) }
        }
    )

    private companion object {
        val NO_FIGURES = listOf(CalendarDate.ISO_DAY, Regex("\\b\\d{1,2}:\\d{2}\\b"))
    }
}
