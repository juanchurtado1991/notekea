package app.notekea.core.notes.domain.index

import app.notekea.core.domain.StringPatterns
import app.notekea.core.domain.markdown.FenceTracker
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.domain.markdown.MarkdownSyntax

/**
 * The blocks a long section splits into: blank-line separated paragraphs, lists and tables, and whole fenced code. A
 * block over [ChunkSize.MAX] is split into pieces of at most [ChunkSize.TARGET].
 */
object ChunkBlocks {
    fun of(
        body: String,
        range: IntRange
    ): List<IntRange> = blocks(body = body, range = range).flatMap {
        pieces(body, it)
    }

    /** A fenced code block is never split by its blank lines. */
    private fun blocks(body: String, range: IntRange): List<IntRange> {
        val blocks = mutableListOf<IntRange>()
        var blockStart = -1
        val fences = FenceTracker()

        lines(body = body, range = range).forEach { line ->
            val text = body.substring(line)
            fences.read(text)

            if (text.isBlank() && !fences.isOpen) {
                if (blockStart >= 0) {
                    blocks += trimmed(
                        body,
                        blockStart until line.first
                    )
                }

                blockStart = -1
            } else if (blockStart < 0) {
                blockStart = line.first
            }
        }

        if (blockStart >= 0) {
            blocks += trimmed(
                body,
                blockStart..range.last
            )
        }

        return blocks.filterNot { it.isEmpty() }
    }

    /** [block] as it is, or its units packed into target-size pieces when it is larger than [ChunkSize.MAX]. */
    private fun pieces(body: String, block: IntRange): List<IntRange> {
        if (ChunkSize.of(body = body, range = block) <= ChunkSize.MAX) return listOf(block)
        val text = body.substring(block)

        val units = if (isLineByLine(text)) {
            lines(body, block)
        } else {
            sentences(body, block)
        }

        return ChunkPacker
            .pack(
                body = body,
                ranges = units.flatMap { hardSplit(body, it) }
            ).map { trimmed(body, it) }
    }

    /** Code, tables and lists are split between lines; prose between sentences. */
    private fun isLineByLine(text: String): Boolean = text.lines().let { lines ->
        lines.any { MarkdownSyntax.FENCE_LINE.containsMatchIn(it) } ||
            lines.all { isLineItem(it) || it.isBlank() }
    }

    /** Each without its line break. */
    internal fun lines(body: String, range: IntRange): List<IntRange> {
        val lines = mutableListOf<IntRange>()
        var start = range.first

        while (start <= range.last) {
            val newline = body.indexOf(StringPatterns.NEW_LINE_CHAR, start)
            val end = if (newline < 0 || newline > range.last) range.last + 1 else newline
            lines += start until end
            start = end + 1
        }

        return lines
    }

    /** Each up to its `.`, `!` or `?` and the space after it. */
    private fun sentences(body: String, range: IntRange): List<IntRange> {
        val ends = SENTENCE_END.findAll(input = body.substring(range)).map {
            range.first + it.range.last
        }

        val starts = listOf(range.first) + ends.map {
            it + 1
        }

        return starts
            .zip(other = ends.toList() + range.last) { start, end ->
                start..end
            }.filterNot { it.isEmpty() }
    }

    /** [range], or cut at spaces when even it is larger than [ChunkSize.MAX] (a sentence without an end). */
    private fun hardSplit(body: String, range: IntRange): List<IntRange> {
        if (ChunkSize.of(body = body, range = range) <= ChunkSize.MAX) return listOf(range)

        val cut = hardCut(body, range)

        return hardSplit(
            body = body,
            range = range.first..cut
        ) + hardSplit(
            body,
            cut + 1..range.last
        )
    }

    /**
     * The last space before the target size, or before the middle when shorter than twice that; there when it has no
     * space.
     */
    private fun hardCut(body: String, range: IntRange): Int {
        val limit = minOf(range.first + HARD_SPLIT_CHARACTERS, (range.first + range.last) / 2)
        return body.lastIndexOf(char = ' ', startIndex = limit).takeIf { it > range.first } ?: limit
    }

    internal fun trimmed(body: String, range: IntRange): IntRange {
        var start = range.first
        var end = range.last

        fun isBlank(index: Int): Boolean = index in start..end && body[index].isWhitespace()
        while (isBlank(start)) start++
        while (isBlank(end)) end--
        return start..end
    }

    // A list item or a table row: the lines a list or a table is split between.
    private fun isLineItem(line: String): Boolean = LineMarks.of(line = line).run {
        isListItem || isTableRow
    }

    private val SENTENCE_END = Regex("[.!?](?=\\s)")

    // Characters of a forced cut, within the target size of a chunk at the estimate's two characters a token.
    private const val HARD_SPLIT_CHARACTERS = ChunkSize.TARGET * 2
}
