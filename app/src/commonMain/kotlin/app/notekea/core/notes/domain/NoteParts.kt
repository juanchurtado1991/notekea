package app.notekea.core.notes.domain

import app.notekea.core.domain.markdown.FenceTracker

/**
 * A note cut into parts none longer than the model is given, for its cards or its text written again: its sections in
 * order, as many in a part as fit, and a section too long for one cut at its paragraphs, then at [max].
 */
object NoteParts {
    fun of(text: String, sections: List<NoteSection>, max: Int): List<String> {
        if (text.length <= max) return listOf(text)

        val pieces = sections
            .map { text.substring(range = it.range).trim() }
            .filter { it.isNotEmpty() }
            .flatMap { cut(text = it, max = max) }

        return packed(pieces = pieces, max = max)
    }

    // [text] in pieces of [max] characters at most: at its paragraphs, never inside a code block, and a block too long
    // at its lines, a line only when it alone is too long (the review of 2026-12-11: a code block with a blank line in
    // it went to the model in two parts, a table cut in the middle of a row).
    private fun cut(text: String, max: Int): List<String> {
        if (text.length <= max) return listOf(text)

        val pieces = blocksOf(text = text).flatMap { block ->
            if (block.length <= max) listOf(block) else linesOf(block = block, max = max)
        }

        return packed(pieces = pieces, max = max)
    }

    // The paragraphs of [text], a code block whole with its blank lines.
    private fun blocksOf(text: String): List<String> {
        val fences = FenceTracker()
        val blocks = mutableListOf<String>()
        var block = mutableListOf<String>()

        text.lines().forEach { line ->
            val isCode = fences.read(text = line) || fences.isOpen
            val isEnd = line.isBlank() && !isCode
            if (isEnd && block.isNotEmpty()) blocks += block.joinToString(separator = "\n")
            if (isEnd) block = mutableListOf() else block += line
        }

        if (block.isNotEmpty()) blocks += block.joinToString(separator = "\n")
        return blocks
    }

    // A block too long, in runs of whole lines of [max] characters at most, each joined by its line breaks.
    private fun linesOf(block: String, max: Int): List<String> = block
        .lines()
        .flatMap { it.chunked(size = max) }
        .fold(initial = emptyList()) { runs, line ->
            val last = runs.lastOrNull()
            val isFitting = last != null && last.length + 1 + line.length <= max
            if (isFitting) runs.dropLast(n = 1) + (last + "\n" + line) else runs + line
        }

    // Consecutive [pieces] joined while they fit in [max].
    private fun packed(
        pieces: List<String>,
        max: Int
    ): List<String> = pieces.fold(initial = emptyList()) { parts, piece ->
        val last = parts.lastOrNull()
        val isFitting = last != null && last.length + PARAGRAPH.length + piece.length <= max
        if (isFitting) parts.dropLast(n = 1) + (last + PARAGRAPH + piece) else parts + piece
    }

    private const val PARAGRAPH = "\n\n"
}
