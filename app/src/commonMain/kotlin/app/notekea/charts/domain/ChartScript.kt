package app.notekea.charts.domain

/**
 * A chart as the chat writes it, a line each: a step alone, or arrows from step to step ("A -> B", `-->`, `→`), an
 * answer its arrow's label ("¿Pagó? -> Enviar: sí"); with no arrow, steps under headings are groups ([ChartGroups]).
 */
object ChartScript {
    private val ARROW = Regex(pattern = "-+>|→")
    private const val LABEL = ": "
    private const val QUESTION = "?"
    private const val CHAINS = ";"
    private val MARKS = Regex(pattern = "^\\s*(?:[-*•]|\\d+[.)])\\s+")
    private val HEADING = Regex(pattern = "^\\s*#{1,6}\\s+(.+)$")

    // Steps with no arrow follow each other; with arrows, a heading is no step. The code lays them out ([ChartLayout]).

    /** The chart [script] describes; null when it names no step. */
    fun chartOf(script: String): Chart? {
        val lines = script.lines()
        val isFlow = lines.any { ARROW.containsMatchIn(input = it) }
        val isGrouped = !isFlow && lines.any { HEADING.matches(input = it) }

        return if (isGrouped) {
            groupsOf(lines = lines)
        } else {
            flowOf(lines = lines.filterNot { HEADING.matches(it) })
        }
    }

    // The ideas under each heading; those before the first, a group with no name. Null when no idea is written.
    private fun groupsOf(lines: List<String>): Chart? {
        val groups = mutableListOf<ChartGroups.Group>()

        lines.forEach { line ->
            val heading = HEADING
                .find(input = line)
                ?.groupValues
                ?.get(1)
                ?.trim()

            val item = line.replace(regex = MARKS, replacement = "").trim()

            when {
                heading != null -> {
                    groups += ChartGroups.Group(name = heading, items = emptyList())
                }

                item.isEmpty() -> {}

                groups.isEmpty() -> {
                    groups += ChartGroups.Group(name = "", items = listOf(item))
                }

                else -> {
                    groups[groups.lastIndex] = groups.last().let {
                        it.copy(items = it.items + item)
                    }
                }
            }
        }

        val isEmpty = groups.all { it.items.isEmpty() }
        return if (isEmpty) null else ChartGroups.of(groups = groups)
    }

    private fun flowOf(lines: List<String>): Chart? {
        val steps = mutableListOf<String>()
        val arrows = mutableListOf<ChartArrow>()

        lines
            .flatMap { chainsOf(line = it) }
            .map { it.replace(regex = MARKS, replacement = "").trim() }
            .filter { it.isNotEmpty() }
            .forEach { line ->
                val chain = chainOf(line = line)
                if (chain == null) steps += line else arrows += chain
            }

        val isEmpty = steps.isEmpty() && arrows.isEmpty()
        if (isEmpty) return null

        // Steps with no arrow read in their order, as a flow is read.
        val joined = arrows.ifEmpty {
            steps.zipWithNext { from, to -> ChartArrow(from = from, to = to) }
        }

        return ChartLayout.of(steps = steps, arrows = joined)
    }

    // Chains written on one line, split by semicolons; a step's own ("Mix flour; add water") stays.
    private fun chainsOf(line: String): List<String> {
        val pieces = line.split(CHAINS)
        val isChains = pieces.count { ARROW.containsMatchIn(input = it) } >= 2
        return if (isChains) pieces else listOf(line)
    }

    // The arrows of one chain, step to step; null when the line is no chain. Right after a question,
    // a step written with a colon holds the answer that leads to it ("Paid? -> Ship: yes"); a
    // question may carry its own ("Paid?: yes -> Ship"). A step pointing at itself points nowhere.
    private fun chainOf(line: String): List<ChartArrow>? {
        val parts = line.split(regex = ARROW).map { it.trim() }
        if (parts.size < 2) return null
        val steps = mutableListOf<ChainStep>()

        parts.forEachIndexed { index, part ->
            val isAfterQuestion = steps.lastOrNull()?.isQuestion == true

            steps += stepOf(
                part = part,
                isAfterQuestion = isAfterQuestion,
                isLast = index == parts.lastIndex
            )
        }

        if (steps.any { it.name.isEmpty() }) return null

        return steps
            .zipWithNext { from, to ->
                val label = to.answerIn.ifEmpty { from.answerOut }
                ChartArrow(from = from.name, to = to.name, label = label)
            }
            .filterNot { it.from == it.to }
    }

    private fun stepOf(part: String, isAfterQuestion: Boolean, isLast: Boolean): ChainStep {
        val before = part.substringBefore(delimiter = LABEL).trim()
        val after = part.substringAfter(delimiter = LABEL, missingDelimiterValue = "").trim()

        return when {
            after.isEmpty() -> {
                ChainStep(name = part)
            }

            before.endsWith(suffix = QUESTION) -> {
                ChainStep(name = before, answerOut = after)
            }

            !isAfterQuestion && isLast -> {
                ChainStep(name = before, answerIn = after)
            }

            !isAfterQuestion -> {
                ChainStep(name = part)
            }

            isAnswerAfter(before = before, after = after, isLast = isLast) -> {
                ChainStep(name = before, answerIn = after)
            }

            else -> {
                ChainStep(name = after, answerIn = before)
            }
        }
    }

    // The answer is the shorter side ("yes", "Pagó"); of two as long, the first inside the chain,
    // the last at its end.
    private fun isAnswerAfter(before: String, after: String, isLast: Boolean): Boolean {
        val sizes = compareValuesBy(after, before, { wordsOf(text = it) }, { it.length })
        return sizes < 0 || (sizes == 0 && isLast)
    }

    private fun wordsOf(text: String): Int = text.split(' ').count { it.isNotBlank() }

    // A step of a chain, with the answer for the arrow to it ([answerIn]) or from it ([answerOut]).
    private data class ChainStep(
        val name: String,
        val answerIn: String = "",
        val answerOut: String = ""
    ) {
        val isQuestion: Boolean get() = name.endsWith(suffix = QUESTION)
    }
}
