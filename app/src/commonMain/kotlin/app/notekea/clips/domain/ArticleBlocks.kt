package app.notekea.clips.domain

import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.domain.markdown.MarkdownPatterns

/** A web article's title without its site's name, and its Markdown blocks without the breadcrumb links above it. */
object ArticleBlocks {
    /**
     * A page's title without its site's name ("Create pages | Documentation | WordPress.org" is "Create pages"), so a
     * section's notes are not all named after the site.
     */
    fun titleOf(title: String): String = title
        .substringBefore(delimiter = " | ")
        .trim()
        .ifEmpty { title.trim() }

    fun cleaned(blocks: List<String>): List<String> {
        // The links above the article's first words lead elsewhere in the site; a page that is all links is an
        // index, and keeps them.
        val trail = blocks.takeWhile { isLinks(it) }

        return if (trail.size == blocks.size) blocks else blocks.drop(trail.size)
    }

    /** Whether every line of [block] is one link alone, as a menu's are. */
    fun isLinks(block: String): Boolean = block.lines().all { line ->
        val marks = LineMarks.of(line.trim())

        val isItem =
            marks.isListItem &&
                !marks.isTask &&
                marks.quoteDepth == 0

        val isPlain = !marks.isMarked || isItem

        isPlain && isLink(line = marks.text)
    }

    // A line that is one Markdown link alone, with words and an address: "[Docs](https://…)".
    private fun isLink(line: String): Boolean = MarkdownPatterns.MARKDOWN_LINK
        .matchEntire(line.trim())
        ?.let { link ->
            link.groupValues[MarkdownPatterns.EMBED_GROUP].isEmpty() &&
                link.groupValues[MarkdownPatterns.TEXT_GROUP].isNotBlank() &&
                link.groupValues[MarkdownPatterns.MARKDOWN_TARGET_GROUP].isNotBlank()
        } == true
}
