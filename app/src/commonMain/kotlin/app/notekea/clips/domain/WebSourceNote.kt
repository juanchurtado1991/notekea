package app.notekea.clips.domain

import app.notekea.core.domain.LineEnds
import app.notekea.core.domain.StringPatterns
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.NoteDocument
import app.notekea.core.notes.domain.frontmatter.FrontmatterBlocks
import app.notekea.core.notes.domain.frontmatter.FrontmatterPatch
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.core.notes.domain.frontmatter.YamlValues

/**
 * A clipped note read back to update the web sources: its source page, its section's depth, the article under "Original
 * text", and the note with a newer article in its place.
 */
object WebSourceNote {
    private const val SOURCE = "source"
    private const val LEVELS = "levels"
    private const val CLIPPED = "clipped"
    private const val ARTICLE = "article-hash"
    private val PAGE = Regex("https?://\\S+")
    private const val BLOCK_BREAK = "\n\n"

    // A page that lost two thirds of a real article is more likely a wall or a "not found" than a new version.
    private const val GONE_SHARE = 3
    private const val REAL_ARTICLE = 400

    /** The address in the note's `source` property; null for a note that was not clipped. */
    fun sourceOf(text: String): String? = valueOf(text, SOURCE)
        ?.takeIf { PAGE.matches(it) }
        ?.replace(oldValue = "%22", newValue = "\"")

    /** The levels of links its section was clipped to, 1 when the note does not say. */
    fun levelsOf(text: String): Int = valueOf(text, LEVELS)?.toIntOrNull() ?: 1

    private fun valueOf(text: String, property: String): String? = FrontmatterBlocks
        .of(frontmatterOf(text))
        ?.blockNamed(property)
        ?.let { YamlValues.unquoted(it.inlineValue) }

    /** The article under "Original text", as it was clipped, its lines ending as an article's do. */
    fun originalOf(text: String): String {
        val heading = originalIn(text) ?: return ""

        return plain(text.substring(heading.last + 1))
    }

    /** What [article], its page read again whole, means for the note at [text]. */
    fun changeOf(text: String, article: String): ArticleChange {
        val mark = markIn(text)
        val kept = originalOf(text)
        val isAsRead = isSame(text, article) || mark.lastRead == hashOf(article)
        val isPartNowWhole = WebClipNote.PART_LOADED in headOf(text) && isSame(text, article)
        val isEdited = mark.kept != null && mark.kept != hashOf(kept)

        // An old mark left as it is would have the page's next change taken for another reading of it. And what the
        // person wrote sets the two readings apart as well, so then nothing tells whether the page changed.
        return when {
            originalIn(text) == null -> ArticleChange.NONE
            isAsRead -> if (mark.isCurrent && !isPartNowWhole) ArticleChange.NONE else ArticleChange.REREAD
            looksGone(text, article) -> ArticleChange.GONE
            !mark.isCurrent && (isEdited || !isRewritten(kept, plain(article))) -> ArticleChange.REREAD
            mark.kept == null -> if (plain(article) in kept) ArticleChange.NONE else ArticleChange.UNKNOWN
            isEdited -> ArticleChange.EDITED
            else -> ArticleChange.NEW
        }
    }

    // Another way of reading a page leaves parts out or takes more in. Where a part of [kept] is gone and another is in
    // its place in [article], the page itself was written again; or only a part's own text is read otherwise (a heading
    // without its "edit"), which cannot be told from a word the page changed: called a change, so that none is hidden.
    private fun isRewritten(kept: String, article: String): Boolean {
        val shared = kept.split(BLOCK_BREAK).toSet() intersect article.split(BLOCK_BREAK).toSet()
        return (placesOf(kept, shared) intersect placesOf(article, shared)).isNotEmpty()
    }

    // Where the parts of [article] that are not [shared] are: each by the shared one before it.
    private fun placesOf(article: String, shared: Set<String>): Set<String> {
        val places = mutableSetOf<String>()
        var before = ""

        article.split(BLOCK_BREAK).forEach { part ->
            if (part in shared) before = part else places += before
        }

        return places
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

        val header = frontmatterOf(text)
        val day = CalendarDate.ofIso(today)
        val dated = day?.let { FrontmatterPatch().set(header, CLIPPED, PropertyValue.Date(it)) } ?: header
        val head = withoutPartLoaded(headOf(text).removePrefix(header))
        val body = LineEnds.withEnds(article.trim(), ending)

        return marked(dated + head + WebClipNote.ORIGINAL + ending + ending + body + ending)
    }

    /** The clipped note [text] saying under its source which article it keeps, so a later edit is told apart. */
    fun marked(text: String): String = withMark(text, ArticleMark(ArticleMark.EXTRACTION, hashOf(originalOf(text))))

    /**
     * The clipped note [text] saying that [article] is what its page gives now, its own article as it is: the next
     * change of the page is told from here, and one the person wrote in still is.
     */
    fun reread(text: String, article: String): String {
        val page = hashOf(article)
        val isSame = isSame(text, article)
        val kept = if (isSame) page else markIn(text).kept
        val head = headOf(text)
        val note = if (isSame) withoutPartLoaded(head) + text.removePrefix(head) else text
        return withMark(note, ArticleMark(ArticleMark.EXTRACTION, kept, page.takeIf { it != kept }))
    }

    private fun withoutPartLoaded(head: String): String {
        val ending = LineEnds.of(head)
        return head.replaceFirst(WebClipNote.PART_LOADED + ending + ending, "")
    }

    private fun withMark(text: String, mark: ArticleMark): String {
        val header = frontmatterOf(text)
        val properties = FrontmatterBlocks.of(header) ?: return text

        val blocks = properties.blocks.filterNot { it.isNamed(ARTICLE) }.flatMap { block ->
            listOfNotNull(block, FrontmatterBlocks.Block(listOf(mark.line), ARTICLE).takeIf { block.isNamed(SOURCE) })
        }

        return properties.copy(blocks).toHeader() + text.removePrefix(header)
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

    private fun markIn(text: String): ArticleMark = ArticleMark.of(frontmatterOf(text)) ?: ArticleMark()

    private fun hashOf(article: String): String = ArticleMark.hashOf(plain(article))

    private fun frontmatterOf(text: String): String = NoteDocument.fromText(text).header
}
