package app.notekea.core.notes.domain.text

import app.notekea.core.common.markdown.FenceTracker

object NoteParts {
    fun of(text: String, sections: List<NoteSection>, max: Int): List<String> {
        if (text.length <= max) return listOf(text)

        val pieces = sections
            .map { text.substring(it.range).trim() }
            .filter { it.isNotEmpty() }
            .flatMap { cut(it, max) }

        return packed(pieces, max)
    }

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
