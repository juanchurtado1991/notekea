package app.notekea.charts.domain

/**
 * A chart as the chat writes it, a line each: a step alone ("Pedido recibido"), or an arrow from one step to
 * another, with its label after a colon ("¿Pagó? -> Enviar: sí"); steps with no arrow follow each other. The code
 * lays it out ([ChartLayout]).
 */
object ChartScript {
    private const val ARROW = "->"
    private const val LABEL = ':'
    private val MARKS = Regex(pattern = "^\\s*(?:[-*•]|\\d+[.)])\\s+")

    /** The chart [script] describes; null when it names no step. */
    fun chartOf(script: String): Chart? {
        val steps = mutableListOf<String>()
        val arrows = mutableListOf<ChartArrow>()

        script
            .lines()
            .map { it.replace(regex = MARKS, replacement = "").trim() }
            .filter { it.isNotEmpty() }
            .forEach { line ->
                val arrow = arrowOf(line = line)
                if (arrow == null) steps += line else arrows += arrow
            }

        val isEmpty = steps.isEmpty() && arrows.isEmpty()
        if (isEmpty) return null

        // Steps with no arrow read in their order, as a flow is read.
        val joined = arrows.ifEmpty {
            steps.zipWithNext { from, to -> ChartArrow(from = from, to = to) }
        }

        return ChartLayout.of(steps = steps, arrows = joined)
    }

    private fun arrowOf(line: String): ChartArrow? {
        if (ARROW !in line) return null
        val from = line.substringBefore(delimiter = ARROW).trim()
        val rest = line.substringAfter(delimiter = ARROW)
        val to = rest.substringBefore(delimiter = LABEL).trim()
        val label = rest.substringAfter(delimiter = LABEL, missingDelimiterValue = "").trim()

        return ChartArrow(from = from, to = to, label = label).takeIf {
            from.isNotEmpty() && to.isNotEmpty()
        }
    }
}
