package app.notekea.charts.domain

/**
 * A chart as the chat writes it, a line each: a step alone ("Pedido recibido"), or arrows from step to step
 * ("A -> B -> C", also written `-->` or `→`), an answer as the arrow's label ("¿Pagó? -> Enviar: sí"); steps with no
 * arrow follow each other. The code lays it out ([ChartLayout]).
 */
object ChartScript {
    private val ARROW = Regex(pattern = "-+>|→")
    private const val LABEL = ": "
    private const val QUESTION = "?"
    private val CHAINS = Regex(pattern = ";\\s*")
    private val MARKS = Regex(pattern = "^\\s*(?:[-*•]|\\d+[.)])\\s+")

    /** The chart [script] describes; null when it names no step. */
    fun chartOf(script: String): Chart? {
        val steps = mutableListOf<String>()
        val arrows = mutableListOf<ChartArrow>()

        script
            .lines()
            .flatMap { it.split(regex = CHAINS) }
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

    // The arrows of one chain, step to step, each answer its arrow's label, wherever the model
    // writes it: after the question ("Paid?: yes -> Ship"), before the step it leads to inside the
    // chain ("Paid? -> yes: Ship -> Done"), after the last ("Paid? -> Ship: yes"). None when a step
    // is blank; a step that points at itself points nowhere.
    private fun chainOf(line: String): List<ChartArrow> {
        val parts = line.split(regex = ARROW).map { it.trim() }
        if (parts.size < 2) return emptyList()

        val steps = parts.mapIndexed { index, part ->
            stepOf(part, index, isLast = index == parts.lastIndex)
        }

        if (steps.any { it.name.isEmpty() }) return emptyList()

        return steps
            .zipWithNext { from, to ->
                ChartArrow(
                    from = from.name,
                    to = to.name,
                    label = to.answerIn.ifEmpty { from.answerOut }
                )
            }
            .filterNot { it.from == it.to }
    }

    private fun stepOf(part: String, index: Int, isLast: Boolean): ChainStep {
        val before = part.substringBefore(delimiter = LABEL).trim()
        val after = part.substringAfter(delimiter = LABEL, missingDelimiterValue = "").trim()

        return when {
            after.isEmpty() -> ChainStep(name = part)
            before.endsWith(suffix = QUESTION) -> ChainStep(name = before, answerOut = after)
            isLast -> ChainStep(name = before, answerIn = after)
            index > 0 -> ChainStep(name = after, answerIn = before)
            else -> ChainStep(name = part)
        }
    }

    // A step of a chain, with the answer written for the arrow to it ([answerIn]) or from it ([answerOut]).
    private data class ChainStep(
        val name: String,
        val answerIn: String = "",
        val answerOut: String = ""
    )
}
