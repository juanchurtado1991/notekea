package app.notekea.clips.domain

import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.domain.markdown.MarkdownPatterns

/**
 * An article's Markdown blocks without what a site writes around every page (fifteen
 * sites): the trail of links above it ("Docs", "Get started"), and its buttons' words ("Back to top", "Edit").
 */
object ArticleBlocks {
    // The words of a button, alone in its block or as a heading ("## Contents"), or a link's ("[Edit](…)").
    private val BUTTON = Regex(
        pattern = "^(back to top|table of contents|in this article|on this page|contents|copy|copied!?|" +
            "edit|edit this page|share|feedback|was this (page|article) helpful\\??|skip to (main )?content|" +
            "view as markdown|tip|note|" +
            "volver arriba|tabla de contenidos?|en esta página|en este artículo|contenidos?|copiar|editar|compartir)$",
        option = RegexOption.IGNORE_CASE
    )

    // Said inside a heading of every page of Google's developer sites.
    private val INSIDE = Regex(
        pattern = "\\s*Stay organized with collections\\s+Save and categorize content based on your preferences\\.",
        option = RegexOption.IGNORE_CASE
    )

    private val BUTTON_LINK = Regex(
        pattern = "^(view as markdown|edit|edit this page|edit on github|back to top|share)$",
        option = RegexOption.IGNORE_CASE
    )

    /**
     * A page's title without its site's name after it: "Create pages | Documentation | WordPress.org" is "Create
     * pages", so a section's notes are not all named after their site.
     */
    fun titleOf(title: String): String = title
        .substringBefore(delimiter = " | ")
        .trim()
        .ifEmpty { title.trim() }

    fun cleaned(blocks: List<String>): List<String> {
        val kept = blocks
            .map { it.replace(INSIDE, replacement = "").trim() }
            .filterNot { block ->
                val marks = LineMarks.of(line = block)
                val words = if (marks.isHeading) marks.headingTitle else block

                val link =
                    linkOf(line = block)?.groupValues?.get(index = MarkdownPatterns.TEXT_GROUP)

                val isButton =
                    BUTTON.matches(input = words) || BUTTON_LINK.matches(input = link.orEmpty())

                words.isEmpty() || isButton
            }

        // The links above the article's first words lead elsewhere in the site; a page that is all links is an
        // index, and keeps them.
        val trail = kept.takeWhile { isLinks(block = it) }

        return if (trail.size == kept.size) kept else kept.drop(n = trail.size)
    }

    private fun isLinks(block: String): Boolean = block.lines().all { line ->
        val marks = LineMarks.of(line = line.trim())

        val isItem =
            marks.isListItem &&
                !marks.isTask &&
                marks.quoteDepth == 0

        val isPlain = !marks.isMarked || isItem

        isPlain && linkOf(line = marks.text) != null
    }

    // A line that is one Markdown link alone, with words and an address: "[Docs](https://…)".
    private fun linkOf(line: String): MatchResult? = MarkdownPatterns.MARKDOWN_LINK
        .matchEntire(input = line.trim())
        ?.takeIf { link ->
            link.groupValues[MarkdownPatterns.EMBED_GROUP].isEmpty() &&
                link.groupValues[MarkdownPatterns.TEXT_GROUP].isNotBlank() &&
                link.groupValues[MarkdownPatterns.MARKDOWN_TARGET_GROUP].isNotBlank()
        }
}
