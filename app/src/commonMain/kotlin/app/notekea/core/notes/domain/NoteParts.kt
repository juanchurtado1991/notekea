package app.notekea.core.notes.domain

import app.notekea.core.domain.markdown.FenceTracker

/**
 * A note cut into parts no longer than [max]: whole sections as many as fit, a too long one cut at its paragraphs, then
 * at [max].
 */
object NoteParts {
    fun of(text: String, sections: List<NoteSection>, max: Int): List<String> {
        if (text.length <= max) return listOf(text)

        val pieces = sections
            .map { text.substring(it.range).trim() }
            .filter { it.isNotEmpty() }
            .flatMap { cut(it, max) }

        return packed(pieces, max)
    }

    // [text] in pieces of [max] characters at most: at its paragraphs, never inside a code block, and a block too long
    // at its lines, a line only when it alone is too long: a code block with a blank line in it stays one part, and
    // a table is never cut in the middle of a row.
    private fun cut(text: String, max: Int): List<String> {
        if (text.length <= max) return listOf(text)

        val pieces = blocksOf(text = text).flatMap { block ->
            if (block.length <= max) {
                listOf(block)
            } else {
                packed(block.lines().flatMap { it.chunked(max) }, max, LINE)
            }
        }

        return packed(pieces, max)
    }

    /** The paragraphs of [text], a code block whole with its blank lines. */
    fun blocksOf(text: String): List<String> {
        val fences = FenceTracker()
        val blocks = mutableListOf<String>()
        var block = mutableListOf<String>()

        text.lines().forEach { line ->
            val isCode = fences.read(line) || fences.isOpen
            val isEnd = line.isBlank() && !isCode
            if (isEnd && block.isNotEmpty()) blocks += block.joinToString("\n")
            if (isEnd) block = mutableListOf() else block += line
        }

        if (block.isNotEmpty()) blocks += block.joinToString("\n")
        return blocks
    }

    // Consecutive [pieces] joined by [separator] while they fit in [max]: paragraphs, or a too long block's lines.
    private fun packed(
        pieces: List<String>,
        max: Int,
        separator: String = PARAGRAPH
    ): List<String> = pieces.fold(emptyList()) { parts, piece ->
        val last = parts.lastOrNull()
        val isFitting = last != null && last.length + separator.length + piece.length <= max
        if (isFitting) parts.dropLast(n = 1) + (last + separator + piece) else parts + piece
    }

    private const val PARAGRAPH = "\n\n"
    private const val LINE = "\n"
}
