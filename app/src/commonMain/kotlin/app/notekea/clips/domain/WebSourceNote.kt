package app.notekea.clips.domain

import app.notekea.core.domain.Fnv1a
import app.notekea.core.domain.LineEnds
import app.notekea.core.domain.StringPatterns
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.notes.domain.NoteDocument

/**
 * A clipped note read back to update the web sources: its source page, its section's depth, the article under "Original
 * text", and the note with a newer article in its place.
 */
object WebSourceNote {
    private val SOURCE = Regex(
        "^source:\\s*\"?(https?://[^\"\\s]+)\"?\\s*$",
        RegexOption.MULTILINE
    )

    private val LEVELS = Regex("^levels:\\s*(\\d)\\s*$", RegexOption.MULTILINE)

    private val CLIPPED = Regex("^clipped:.*$", RegexOption.MULTILINE)
    private val ARTICLE = Regex("^article-hash:\\s*[\"']?([0-9a-f]+)[\"']?\\s*$", RegexOption.MULTILINE)

    // A page that lost two thirds of a real article is more likely a wall or a "not found" than a new version.
    private const val GONE_SHARE = 3
    private const val REAL_ARTICLE = 400

    /** The address in the note's `source` property; null for a note that was not clipped. */
    fun sourceOf(text: String): String? = SOURCE
        .find(frontmatterOf(text))
        ?.groupValues
        ?.get(index = 1)
        ?.replace(oldValue = "%22", newValue = "\"")

    /** The levels of links its section was clipped to, 1 when the note does not say. */
    fun levelsOf(text: String): Int = LEVELS
        .find(frontmatterOf(text))
        ?.groupValues
        ?.get(index = 1)
        ?.toIntOrNull()
        ?: 1

    /** The article under "Original text", as it was clipped, its lines ending as an article's do. */
    fun originalOf(text: String): String {
        val heading = originalIn(text) ?: return ""

        return plain(text.substring(heading.last + 1))
    }

    /** What [article], its page read again, means for the note at [text]. */
    fun changeOf(text: String, article: String): ArticleChange {
        val clipped = ARTICLE
            .find(frontmatterOf(text))
            ?.groupValues
            ?.get(index = 1)

        return when {
            originalIn(text) == null || isSame(text, article) || clipped == markOf(article) -> ArticleChange.NONE
            looksGone(text, article) -> ArticleChange.GONE
            clipped == null -> if (plain(article) in originalOf(text)) ArticleChange.NONE else ArticleChange.UNKNOWN
            clipped != markOf(originalOf(text)) -> ArticleChange.EDITED
            else -> ArticleChange.NEW
        }
    }

    /** Whether [article], read again, says what the note at [text] already keeps. */
    fun isSame(text: String, article: String): Boolean = originalOf(text = text) == plain(article)

    /**
     * Whether [article] looks like the page went away (a cookie wall, a "not found" that answers as a page): far
     * shorter than the real article the note at [text] keeps, which is then left as it is.
     */
    fun looksGone(text: String, article: String): Boolean {
        val kept = originalOf(text).length
        return kept >= REAL_ARTICLE && article.trim().length * GONE_SHARE < kept
    }

    /** Whether [text] is a section's index: it lists its pages above its original text. */
    fun hasPages(text: String): Boolean =
        LineMarks.headingLineIn(text = headOf(text), written = WebClipSection.PAGES) != null

    /**
     * [text] with [article] as its original text and [today] as the day it was clipped: what the person or the model
     * wrote above it stays as it is, and the note keeps its own line endings. A note without the heading keeps no
     * article and stays as it is.
     */
    fun updated(text: String, article: String, today: String): String {
        if (originalIn(text) == null) return text
        val ending = LineEnds.of(text)

        val head = headOf(text = text).replaceFirst(
            CLIPPED,
            WebClipNote.CLIPPED + today
        )

        val body = LineEnds.withEnds(article.trim(), ending)

        return marked(head + WebClipNote.ORIGINAL + ending + ending + body + ending)
    }

    /** The clipped note [text] saying under its source which article it keeps, so one written in later is told apart. */
    fun marked(text: String): String {
        val header = frontmatterOf(text)
        val ending = LineEnds.of(text)
        // Quoted: a mark of digits alone would be read as a number, and rounded.
        val mark = "${WebClipNote.ARTICLE}\"${markOf(originalOf(text))}\""

        val lines = header.split(ending).flatMap { line ->
            when {
                ARTICLE.matches(line) -> emptyList()
                SOURCE.matches(line) -> listOf(line, mark)
                else -> listOf(line)
            }
        }

        return lines.joinToString(ending) + text.removePrefix(header)
    }

    /**
     * The index [text] with [links] ("Folder/Page|Page") added at the end of its list of pages, which is above its
     * original text: a list inside the article is the page's own and never touched.
     */
    fun withPages(text: String, links: List<String>): String {
        if (links.isEmpty()) return text
        val head = headOf(text)
        val rest = text.removePrefix(head)
        val ending = LineEnds.of(text)

        val added = links.map {
            val link = MarkdownSyntax.WIKI_LINK_OPEN + it + MarkdownSyntax.WIKI_LINK_CLOSE
            MarkdownSyntax.BULLET + link
        }

        val lines = head.split(ending).toMutableList()

        val pages = lines.indexOfFirst {
            LineMarks.isHeadingLine(it, WebClipSection.PAGES)
        }

        if (pages < 0) {
            // An index clipped alone has no list yet: it gets one above its original text.
            val list = (listOf(WebClipSection.PAGES, "") + added + "").joinToString(ending)

            return head + list + ending + rest
        }

        val last = lines.indexOfLast(::isPageLine)
        lines.addAll(if (last > pages) last + 1 else pages + 1, added)

        return lines.joinToString(separator = ending) + rest
    }

    /** The names of the pages the index [text] lists, as its links call them ("- [[Docs/Rows|Rows]]" is "Rows"). */
    fun pagesOf(text: String): List<String> = headOf(text = text)
        .lines()
        .filter(::isPageLine)
        .mapNotNull { LineMarks.of(it).bulletText }
        .map { item ->
            MarkdownPatterns
                .withLinksShown(text = item)
                .substringAfterLast('/')
                .trim()
        }

    // A line of the list of pages: an item that opens with a wiki link ("- [[Docs/Rows|Rows]]").
    private fun isPageLine(line: String): Boolean = LineMarks
        .of(line = line)
        .bulletText
        ?.let { MarkdownPatterns.WIKI_LINK.matchesAt(it, 0) } == true

    // What is above the "Original text" heading; the whole note when it has none.
    private fun headOf(text: String): String {
        val heading = originalIn(text) ?: return text
        return text.substring(0, heading.first)
    }

    // The heading alone on its line: "### Original text" or "## Original text of the law" are the person's own.
    private fun originalIn(text: String): IntRange? = LineMarks.headingLineIn(text, WebClipNote.ORIGINAL)

    private fun plain(article: String): String = LineEnds.withEnds(article, StringPatterns.NEW_LINE).trim()

    private fun markOf(article: String): String = Fnv1a.hexOf(
        plain(article).fold(Fnv1a.START) { hash, char -> Fnv1a.next(hash, char.code.toLong()) }
    )

    private fun frontmatterOf(text: String): String = NoteDocument.fromText(text).header
}
