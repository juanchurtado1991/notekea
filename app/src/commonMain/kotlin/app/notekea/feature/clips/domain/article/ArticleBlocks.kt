package app.notekea.feature.clips.domain.article

import app.notekea.core.common.markdown.LineMarks
import app.notekea.core.common.markdown.MarkdownPatterns

object ArticleBlocks {
    fun titleOf(title: String): String = title
        .substringBefore(delimiter = " | ")
        .trim()
        .ifEmpty { title.trim() }

    fun cleaned(blocks: List<String>): List<String> {
        val trail = blocks.takeWhile { isLinks(it) }

        return if (trail.size == blocks.size) blocks else blocks.drop(trail.size)
    }

    fun isLinks(block: String): Boolean = block.lines().all { line ->
        val marks = LineMarks.of(line.trim())

        val isItem =
            marks.isListItem &&
                !marks.isTask &&
                marks.quoteDepth == 0

        val isPlain = !marks.isMarked || isItem

        isPlain && isLink(line = marks.text)
    }

    private fun isLink(line: String): Boolean = MarkdownPatterns.MARKDOWN_LINK
        .matchEntire(line.trim())
        ?.let { link ->
            link.groupValues[MarkdownPatterns.EMBED_GROUP].isEmpty() &&
                link.groupValues[MarkdownPatterns.TEXT_GROUP].isNotBlank() &&
                link.groupValues[MarkdownPatterns.MARKDOWN_TARGET_GROUP].isNotBlank()
        } == true
}
