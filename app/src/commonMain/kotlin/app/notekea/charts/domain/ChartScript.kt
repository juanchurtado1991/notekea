package app.notekea.charts.domain

/**
 * A chart as the chat writes it, a line each: a step alone ("Pedido recibido"), or arrows from step to step
 * ("A -> B -> C", also written `-->` or `→`), an answer as the arrow's label ("¿Pagó? -> Enviar: sí"); steps with no
 * arrow follow each other. The code lays it out ([ChartLayout]).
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

    // The arrows of one line, step to step, each answer its arrow's label: before its step inside
    // the chain ("Paid? -> yes: Ship -> Done"), after the last ("Paid? -> Ship: yes"). None when a
    // step is blank; a step that points at itself points nowhere.
    private fun chainOf(line: String): List<ChartArrow> {
        val parts = line.split(regex = ARROW).map { it.trim() }
        if (parts.size < 2) return emptyList()

        val inside = parts.dropLast(n = 1).mapIndexed { index, part ->
            ledOf(
                part = part,
                isFirst = index == 0
            )
        }

        val steps = inside + lastOf(part = parts.last())
        if (steps.any { it.first.isEmpty() }) return emptyList()

        return steps
            .zipWithNext { (from, _), (to, label) ->
                ChartArrow(from = from, to = to, label = label)
            }
            .filterNot { it.from == it.to }
    }

    // A step inside the chain and the answer that leads to it, written before it: "yes: Ship".
    private fun ledOf(part: String, isFirst: Boolean): Pair<String, String> {
        val isLed = !isFirst && LABEL in part
        if (!isLed) return part to ""
        val answer = part.substringBefore(delimiter = LABEL).trim()
        return part.substringAfter(delimiter = LABEL).trim() to answer
    }

    // The last step and its answer, written after it: "Ship: yes".
    private fun lastOf(part: String): Pair<String, String> =
        part.substringBefore(delimiter = LABEL).trim() to
            part.substringAfter(delimiter = LABEL, missingDelimiterValue = "").trim()
}
