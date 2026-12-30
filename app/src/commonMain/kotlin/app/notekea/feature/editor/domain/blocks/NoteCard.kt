package app.notekea.feature.editor.domain.blocks

import app.notekea.core.common.StringPatterns.NEW_LINE_CHAR
import app.notekea.core.common.lineEndAt
import app.notekea.core.common.markdown.FenceTracker
import app.notekea.core.common.markdown.MarkdownBlocks
import app.notekea.feature.editor.domain.embeds.Embed
import app.notekea.feature.editor.domain.embeds.EmbedFinder

data class NoteCard(
    val kind: CardKind,
    val start: Int,
    val end: Int,
    val embed: Embed? = null
) {
    val range: IntRange get() = start until end

    companion object {
        private val EMBEDS = EmbedFinder()

        fun of(text: String, start: Int, isDeck: Boolean = false): NoteCard? {
            val content = text.trimEnd()
            val end = start + content.length
            val firstLine = content.substringBefore(NEW_LINE_CHAR)

            val embed = embedOf(content)

            return when {
                embed != null -> {
                    val range = start + embed.range.first..start + embed.range.last
                    NoteCard(CardKind.FILE, start, end, embed.copy(range))
                }

                isDeck && DeckBlock.of(text = content) != null -> {
                    NoteCard(CardKind.DECK, start, end)
                }

                isDivider(content) -> {
                    NoteCard(CardKind.DIVIDER, start, end)
                }

                !isCode(content) -> {
                    null
                }

                MarkdownBlocks.isQueryOpening(firstLine) -> {
                    NoteCard(CardKind.QUERY, start, end)
                }

                else -> {
                    NoteCard(CardKind.CODE, start, end)
                }
            }
        }

        fun isEmbed(text: CharSequence, start: Int, end: Int): Boolean = MarkdownBlocks.opensEmbed(text, start) &&
            embedOf(line = text.substring(start, end).trimEnd()) != null

        fun isDivider(line: String): Boolean = MarkdownBlocks.isRule(line, false)

        private fun embedOf(line: String): Embed? {
            val isCandidate = MarkdownBlocks.opensEmbed(line) && NEW_LINE_CHAR !in line
            if (!isCandidate) return null
            return EMBEDS.embeds(line).singleOrNull { it.isOwnLine }
        }

        private fun isCode(text: String): Boolean {
            val isFenceFirst = text.firstOrNull()?.let(MarkdownBlocks::isFenceChar) == true
            if (!isFenceFirst) return false
            val fences = FenceTracker()
            var lineStart = 0

            while (lineStart < text.length) {
                val lineEnd = text.lineEndAt(lineStart)
                fences.read(text, lineStart, lineEnd)
                if (!fences.isOpen) return lineStart > 0 && lineEnd == text.length
                lineStart = lineEnd + 1
            }

            return false
        }
    }
}
