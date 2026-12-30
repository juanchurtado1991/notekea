package app.notekea.feature.editor.domain.editing

import app.notekea.core.common.StringPatterns.NEW_LINE_CHAR

/** Which line of the text before each line after is, so changes apart from each other are not taken for one. */
class LineMatches(private val before: String, private val after: String) {
    private val old = before.split(NEW_LINE_CHAR)
    private val new = after.split(NEW_LINE_CHAR)
    private val matches = arrayOfNulls<Int>(old.size)

    init {
        match(Span(old.indices, new.indices))
    }

    /** Where the lines from [start] to [end] are in both texts, with the changed ones around when they changed. */
    fun around(start: Int, end: Int): Span {
        val first = before.substring(0, start).count { it == NEW_LINE_CHAR }
        val last = before.substring(0, end).count { it == NEW_LINE_CHAR }
        val (oldFirst, newFirst) = matchAt(first) ?: afterMatch(first)
        val (oldLast, newLast) = matchAt(last) ?: beforeMatch(last)

        return Span(
            offsetsOf(old, oldFirst, oldLast, before.length),
            offsetsOf(new, newFirst, newLast, after.length)
        )
    }

    private fun matchAt(line: Int): Pair<Int, Int>? = matches[line]?.let { line to it }

    private fun afterMatch(line: Int): Pair<Int, Int> = (line downTo 0)
        .firstNotNullOfOrNull(::matchAt)
        ?.let { (oldLine, newLine) -> oldLine + 1 to newLine + 1 } ?: (0 to 0)

    private fun beforeMatch(line: Int): Pair<Int, Int> = (line..old.lastIndex)
        .firstNotNullOfOrNull(::matchAt)
        ?.let { (oldLine, newLine) -> oldLine - 1 to newLine - 1 } ?: (old.lastIndex to new.lastIndex)

    private fun offsetsOf(lines: List<String>, first: Int, last: Int, length: Int): IntRange {
        val start = lines.take(first).sumOf { it.length + 1 }.coerceAtMost(length)
        if (last < first) return start until start
        return start until start + lines.subList(first, last + 1).sumOf { it.length + 1 } - 1
    }

    private fun match(span: Span) {
        val inside = withoutEqualEnds(span)
        val anchors = anchorsIn(inside)
        if (anchors.isEmpty()) return

        var oldStart = inside.before.first
        var newStart = inside.after.first

        anchors.forEach { (oldLine, newLine) ->
            matches[oldLine] = newLine
            match(Span(oldStart until oldLine, newStart until newLine))
            oldStart = oldLine + 1
            newStart = newLine + 1
        }

        match(Span(oldStart..inside.before.last, newStart..inside.after.last))
    }

    private fun withoutEqualEnds(span: Span): Span {
        var oldStart = span.before.first
        var newStart = span.after.first
        var oldEnd = span.before.last
        var newEnd = span.after.last

        while (oldStart <= oldEnd && newStart <= newEnd && old[oldStart] == new[newStart]) {
            matches[oldStart++] = newStart++
        }

        while (oldStart <= oldEnd && newStart <= newEnd && old[oldEnd] == new[newEnd]) {
            matches[oldEnd--] = newEnd--
        }

        return Span(oldStart..oldEnd, newStart..newEnd)
    }

    /** The lines written once in both texts, as many as keep their order. */
    private fun anchorsIn(span: Span): List<Pair<Int, Int>> {
        val places = onceIn(new, span.after)

        val pairs = onceIn(old, span.before)
            .mapNotNull { (line, oldLine) -> places[line]?.let { oldLine to it } }
            .sortedBy { it.first }

        // The last pair of the best run of each length, and the pair before each one in its run.
        val ends = mutableListOf<Int>()
        val previous = arrayOfNulls<Int>(pairs.size)

        pairs.forEachIndexed { index, (_, newLine) ->
            val shorter = -ends.binarySearchBy(newLine) { pairs[it].second } - 1
            previous[index] = ends.getOrNull(shorter - 1)
            if (shorter == ends.size) ends += index else ends[shorter] = index
        }

        return generateSequence(ends.lastOrNull()) { previous[it] }
            .map { pairs[it] }
            .toList()
            .asReversed()
    }

    private fun onceIn(lines: List<String>, range: IntRange): Map<String, Int> = range
        .groupBy { lines[it] }
        .filterValues { it.size == 1 }
        .mapValues { it.value.single() }

    data class Span(val before: IntRange, val after: IntRange)
}
