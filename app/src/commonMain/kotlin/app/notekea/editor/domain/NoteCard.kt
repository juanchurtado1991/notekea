package app.notekea.editor.domain

import app.notekea.core.domain.StringPatterns.NEW_LINE_CHAR
import app.notekea.core.domain.lineEndAt
import app.notekea.core.domain.markdown.FenceTracker
import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.domain.markdown.MarkdownSyntax

/**
 * A block of a note that is always drawn, never edited as text: an embedded file on a line of its own ([embed]), a
 * divider, a closed code or query block, or the study cards of a deck, from [start] to [end] (exclusive) in the note.
 */
data class NoteCard(
    val kind: CardKind,
    val start: Int,
    val end: Int,
    val embed: Embed? = null
) {
    val range: IntRange get() = start until end

    companion object {
        private const val EMBED_MARK = MarkdownPatterns.EMBED_MARK + MarkdownSyntax.LINK_TEXT_OPEN
        private const val FENCE_CHARS = "`~"
        private val DIVIDER =
            Regex(pattern = "(?:(?:-[ \\t]*){3,}|(?:\\*[ \\t]*){3,}|(?:_[ \\t]*){3,})")
        private val EMBEDS = EmbedFinder()

        /** The card that [text], a block of the note ([isDeck]) [start] characters into it, is; null for any other. */
        fun of(text: String, start: Int, isDeck: Boolean = false): NoteCard? {
            val content = text.trimEnd()
            val end = start + content.length
            val firstLine = content.substringBefore(delimiter = NEW_LINE_CHAR)

            val embed = embedOf(line = content)

            return when {
                embed != null -> {
                    val range = start + embed.range.first..start + embed.range.last
                    NoteCard(CardKind.FILE, start, end, embed.copy(range = range))
                }

                isDeck && DeckBlock.of(text = content) != null -> {
                    NoteCard(kind = CardKind.DECK, start = start, end = end)
                }

                isDivider(line = content) -> {
                    NoteCard(kind = CardKind.DIVIDER, start = start, end = end)
                }

                !isCode(text = content) -> {
                    null
                }

                firstLine.trimEnd() == MarkdownSyntax.QUERY_FENCE -> {
                    NoteCard(kind = CardKind.QUERY, start = start, end = end)
                }

                else -> {
                    NoteCard(kind = CardKind.CODE, start = start, end = end)
                }
            }
        }

        /** Whether the line of [text] from [start] to [end] is an embedded file and nothing else. */
        fun isEmbed(text: CharSequence, start: Int, end: Int): Boolean =
            text.startsWith(prefix = EMBED_MARK, startIndex = start) &&
                embedOf(line = text.substring(startIndex = start, endIndex = end).trimEnd()) != null

        /** Whether [line] is a divider when it opens a block; under a text, dashes make a title of it. */
        fun isDivider(line: String): Boolean = DIVIDER.matches(input = line)

        private fun embedOf(line: String): Embed? {
            val isCandidate = line.startsWith(prefix = EMBED_MARK) && NEW_LINE_CHAR !in line
            if (!isCandidate) return null
            return EMBEDS.embeds(text = line, includeNotes = true).singleOrNull { it.isOwnLine }
        }

        /** Whether [text] is one closed code block: its first line opens a fence that only its last one closes. */
        private fun isCode(text: String): Boolean {
            val isFenceFirst = text.isNotEmpty() && text.first() in FENCE_CHARS
            if (!isFenceFirst) return false
            val fences = FenceTracker()
            var lineStart = 0

            while (lineStart < text.length) {
                val lineEnd = text.lineEndAt(index = lineStart)
                fences.read(text = text, start = lineStart, end = lineEnd)
                if (!fences.isOpen) return lineStart > 0 && lineEnd == text.length
                lineStart = lineEnd + 1
            }

            return false
        }
    }
}
