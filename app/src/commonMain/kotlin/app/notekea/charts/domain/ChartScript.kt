package app.notekea.charts.domain

import app.notekea.core.domain.markdown.LineMarks

/**
 * A chart as the chat writes it, a line each: a step alone, or arrows from step to step ("A -> B", `-->`, `→`), an
 * answer its arrow's label ("¿Pagó? -> Enviar: sí"); with no arrow, steps under headings are groups ([ChartGroups]).
 */
object ChartScript {
    private val ARROW = Regex(pattern = "-+>|→")
    private const val LABEL = ": "
    private const val QUESTION = "?"
    private const val CHAINS = ";"

    // A bullet the chat writes that is no Markdown's; a list's own marker is read by LineMarks.
    private val PLAIN_BULLET = Regex(pattern = "^\\s*•\\s+")

    // Two kinds at least, each with an idea, make groups: a title over plain steps is still a flowchart.
    private const val MIN_GROUPS = 2

    /** The chart [script] describes; null when it names no step. */
    fun chartOf(script: String): Chart? {
        val lines = script.lines().map(::unmarked)
        val isFlow = lines.any { ARROW.containsMatchIn(input = it) }
        val groups = if (isFlow) emptyList() else groupsOf(lines = lines)
        if (groups.size >= MIN_GROUPS) return ChartGroups.of(groups = groups)

        // With arrows, or with too few kinds, a heading is no step: steps follow each other ([ChartLayout]).
        return flowOf(
            lines = lines.filterNot {
                titleOf(line = it) != null
            }
        )
    }

    // [line] without its list marker or bullet.
    private fun unmarked(line: String): String {
        val marks = LineMarks.of(line = line)

        return if (marks.isListItem) {
            marks.text
        } else {
            line.replace(regex = PLAIN_BULLET, replacement = "")
        }
    }

    // A heading's level and title; null for a line that is no heading or has no title.
    private fun titleOf(line: String): Pair<Int, String>? {
        val marks = LineMarks.of(line = line)
        val title = marks.headingTitle
        val isTitled = marks.isSectionHeading && title.isNotEmpty()

        return if (isTitled) {
            marks.headingLevel to title
        } else {
            null
        }
    }

    // The ideas under each heading of the kinds' level, the one most headings have ("##" four times under a "#"
    // title): lines before the first, under a heading of another level, and headings with none are left out.
    private fun groupsOf(lines: List<String>): List<ChartGroups.Group> {
        val levels = lines.mapNotNull { titleOf(line = it)?.first }

        val level = levels
            .groupingBy { it }
            .eachCount()
            .maxWithOrNull(compareBy({ it.value }, { it.key }))
            ?.key

        val groups = mutableListOf<ChartGroups.Group>()
        var isKind = false

        lines.forEach { line ->
            val heading = titleOf(line = line)
            val item = line.trim()

            val isIdea =
                isKind &&
                    item.isNotEmpty() &&
                    !LineMarks.of(line = item).isHeading

            if (heading != null) {
                isKind = heading.first == level

                if (isKind) {
                    groups += ChartGroups.Group(name = heading.second, items = emptyList())
                }
            } else if (isIdea) {
                groups[groups.lastIndex] = groups.last().let { it.copy(items = it.items + item) }
            }
        }

        return groups.filter { it.items.isNotEmpty() }
    }

    private fun flowOf(lines: List<String>): Chart? {
        val steps = mutableListOf<String>()
        val arrows = mutableListOf<ChartArrow>()

        // What an arrow with nothing before it leaves.
        var source = ""

        lines
            .flatMap { chainsOf(line = it) }
            .map { unmarked(line = it).trim() }
            .filter { it.isNotEmpty() }
            .forEach { line ->
                // An arrow with nothing before it leaves the last step written alone, or the one the last arrow left:
                // "Recipes", "-> Arepas", "-> Pancakes" is a centre and its branches, not a chain of steps named
                // "-> …".
                val isOpen = ARROW.matchesAt(input = line, index = 0)
                val whole = if (isOpen) "$source $line" else line
                val chain = chainOf(line = whole)
                if (chain == null) steps += line else arrows += chain
                source = if (chain == null) line else chain.lastOrNull()?.from ?: source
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
