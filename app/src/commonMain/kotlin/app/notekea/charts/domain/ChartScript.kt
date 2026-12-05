package app.notekea.charts.domain

/**
 * A chart as the chat writes it, a line each: a step alone ("Pedido recibido"), or arrows from step to step
 * ("A -> B -> C", also written `-->` or `→`), the last one's label after a colon and a space ("¿Pagó? -> Enviar: sí");
 * steps with no arrow follow each other. The code lays it out ([ChartLayout]).
 */
object ChartScript {
    private val ARROW = Regex(pattern = "-+>|→")
    private const val LABEL = ": "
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
                val chain = chainOf(line = line)
                if (chain.isEmpty()) steps += line else arrows += chain
            }

        val isEmpty = steps.isEmpty() && arrows.isEmpty()
        if (isEmpty) return null

        // Steps with no arrow read in their order, as a flow is read.
        val joined = arrows.ifEmpty {
            steps.zipWithNext { from, to -> ChartArrow(from = from, to = to) }
        }

        return ChartLayout.of(steps = steps, arrows = joined)
    }

    // The arrows of one line, step to step, the label on the last; none when a step of it is blank.
    private fun chainOf(line: String): List<ChartArrow> {
        val parts = line.split(regex = ARROW)
        if (parts.size < 2) return emptyList()
        val last = parts.last()
        val to = last.substringBefore(delimiter = LABEL)
        val label = last.substringAfter(delimiter = LABEL, missingDelimiterValue = "").trim()
        val chain = (parts.dropLast(n = 1) + to).map { it.trim() }
        if (chain.any { it.isEmpty() }) return emptyList()
        val arrows = chain.zipWithNext { from, next -> ChartArrow(from = from, to = next) }
        return arrows.dropLast(n = 1) + arrows.last().copy(label = label)
    }
}
