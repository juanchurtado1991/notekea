package app.notekea.feature.clips.domain.update

import app.notekea.core.common.LineEnds
import app.notekea.core.common.StringPatterns
import app.notekea.core.common.markdown.LineMarks
import app.notekea.core.common.time.CalendarDate
import app.notekea.core.notes.domain.frontmatter.FrontmatterBlocks
import app.notekea.core.notes.domain.frontmatter.FrontmatterPatch
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.core.notes.domain.frontmatter.YamlValues
import app.notekea.core.notes.domain.text.NoteDocument
import app.notekea.feature.clips.domain.article.ArticleChange
import app.notekea.feature.clips.domain.article.ArticleMark
import app.notekea.feature.clips.domain.clip.WebClipNote
import app.notekea.feature.clips.domain.section.ListedPage
import app.notekea.feature.clips.domain.section.WebClipSection

object WebSourceNote {
    private const val SOURCE = "source"
    private const val LEVELS = "levels"
    private const val CLIPPED = "clipped"
    private const val ARTICLE = "article-hash"
    private val PAGE = Regex("https?://\\S+")
    private const val BLOCK_BREAK = "\n\n"

    // A page that lost two thirds of a real article is likely a wall or "not found".
    private const val GONE_SHARE = 3
    private const val REAL_ARTICLE = 400

    fun sourceOf(text: String): String? = valueOf(text, SOURCE)
        ?.takeIf { PAGE.matches(it) }
        ?.replace(oldValue = "%22", newValue = "\"")

    fun levelsOf(text: String): Int = valueOf(text, LEVELS)?.toIntOrNull() ?: 1

    private fun valueOf(text: String, property: String): String? = FrontmatterBlocks
        .of(frontmatterOf(text))
        ?.blockNamed(property)
        ?.let { YamlValues.unquoted(it.inlineValue) }

    fun originalOf(text: String): String {
        val heading = originalIn(text) ?: return ""

        return plain(text.substring(heading.last + 1))
    }

    fun changeOf(text: String, article: String): ArticleChange {
        val mark = markIn(text)
        val kept = originalOf(text)
        val isAsRead = isSame(text, article) || mark.lastRead == hashOf(article)
        val isPartNowWhole = WebClipNote.PART_LOADED in headOf(text) && isSame(text, article)
        val isEdited = mark.kept != null && mark.kept != hashOf(kept)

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

    // A part gone with another in its place counts as a change, so no real change is hidden.
    private fun isRewritten(kept: String, article: String): Boolean {
        val shared = kept.split(BLOCK_BREAK).toSet() intersect article.split(BLOCK_BREAK).toSet()
        return (placesOf(kept, shared) intersect placesOf(article, shared)).isNotEmpty()
    }

    private fun placesOf(article: String, shared: Set<String>): Set<String> {
        val places = mutableSetOf<String>()
        var before = ""

        article.split(BLOCK_BREAK).forEach { part ->
            if (part in shared) before = part else places += before
        }

        return places
    }

    fun isSame(text: String, article: String): Boolean = originalOf(text = text) == plain(article)

    fun looksGone(text: String, article: String): Boolean {
        val kept = originalOf(text).length
        return kept >= REAL_ARTICLE && article.trim().length * GONE_SHARE < kept
    }

    fun hasPages(text: String): Boolean =
        LineMarks.headingLineIn(text = headOf(text), written = WebClipSection.PAGES) != null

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

    fun marked(text: String): String = withMark(text, ArticleMark(ArticleMark.EXTRACTION, hashOf(originalOf(text))))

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

    /** Only the list above the original text is touched; a list inside the article is the page's own. */
    internal fun withPages(text: String, pages: List<ListedPage>): String {
        if (pages.isEmpty()) return text
        val head = headOf(text)
        val rest = text.removePrefix(head)
        val ending = LineEnds.of(text)

        val added = pages.map { it.line }
        val lines = head.split(ending).toMutableList()

        val heading = lines.indexOfFirst {
            LineMarks.isHeadingLine(it, WebClipSection.PAGES)
        }

        if (heading < 0) {
            val list = (listOf(WebClipSection.PAGES, "") + added + "").joinToString(ending)

            return head + list + ending + rest
        }

        val last = lines.indexOfLast { ListedPage.of(it) != null }
        lines.addAll(if (last > heading) last + 1 else heading + 1, added)

        return lines.joinToString(separator = ending) + rest
    }

    internal fun pagesOf(text: String): List<ListedPage> = headOf(text = text).lines().mapNotNull(ListedPage::of)

    private fun headOf(text: String): String {
        val heading = originalIn(text) ?: return text
        return text.substring(0, heading.first)
    }

    // The heading must be alone on its line: "### Original text" and longer headings are the person's own.
    private fun originalIn(text: String): IntRange? = LineMarks.headingLineIn(text, WebClipNote.ORIGINAL)

    private fun plain(article: String): String = LineEnds.withEnds(article, StringPatterns.NEW_LINE).trim()

    private fun markIn(text: String): ArticleMark = ArticleMark.of(frontmatterOf(text)) ?: ArticleMark()

    private fun hashOf(article: String): String = ArticleMark.hashOf(plain(article))

    private fun frontmatterOf(text: String): String = NoteDocument.fromText(text).header
}
