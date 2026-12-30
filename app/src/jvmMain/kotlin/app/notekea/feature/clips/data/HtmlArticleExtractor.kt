package app.notekea.feature.clips.data

import app.notekea.core.common.Outcome
import app.notekea.core.common.markdown.LineMarks
import app.notekea.core.web.domain.PageProblem
import app.notekea.feature.clips.domain.article.Article
import app.notekea.feature.clips.domain.article.ArticleBlocks
import app.notekea.feature.clips.domain.article.ArticleExtractor
import app.notekea.feature.clips.domain.article.FetchedPage
import app.notekea.feature.clips.domain.article.PageAddress
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element

class HtmlArticleExtractor : ArticleExtractor {
    override fun extract(page: FetchedPage): Outcome<Article, PageProblem> {
        val document = Jsoup.parse(page.html, page.url)
        sayLabels(document)

        val title = titleOf(document)
        val hasHeading = document.selectFirst("h1") != null
        val marked = document.select(MAIN).firstOrNull { !hasHeading || it.selectFirst("h1") != null }
        val main = marked?.let { blocksOf(it, title) }.orEmpty()
        val isMarked = proseOf(main) > 0
        val found = if (isMarked) main else blocksOf(document.body(), title)
        val words = found.sumOf { PageWords.of(it) }
        val least = if (isMarked) MIN_MAIN_WORDS else MIN_WORDS

        val paragraphs = if (words < least) PageDescription.of(document) else found
        if (paragraphs.isEmpty()) return Outcome.Failure(PageProblem.NOT_ARTICLE)

        return Outcome.Success(Article(title.ifEmpty { paragraphs.first().take(TITLE_CHARS) }, paragraphs))
    }

    private fun titleOf(document: Document): String {
        // A stray tag makes the parser move the whole head into the body, so the title is put back.
        document.select(TITLE).firstOrNull { it.hasText() }?.let { document.head().prependChild(it) }
        val title = document.title()

        return document
            .select("h1")
            .map { it.text() }
            .filter { it.isNotEmpty() && title.startsWith(it, true) }
            .maxByOrNull { it.length }
            ?: ArticleBlocks.titleOf(title)
    }

    private fun sayLabels(document: Document) = document
        .select(LABELLED)
        .filter { part -> part.select(ANY).all { it.ownText().isBlank() || it.closest(UNSAID) != null } }
        .forEach { it.text(it.attr("aria-label")) }

    private fun blocksOf(root: Element, title: String): List<String> {
        root.select(CHROME).remove()
        root.select(BESIDE).filterNot(::isNote).forEach { it.remove() }
        contentsOf(root).forEach { it.remove() }
        trailsOf(root).forEach { it.remove() }

        root
            .select(BLOCK_LINKS)
            .filter { isOfPage(it) }
            .forEach { it.remove() }

        val named = title.trim()

        val blocks = HtmlMarkdown.blocksOf(root).distinct()

        return ArticleBlocks
            .cleaned(blocks = blocks)
            .filterIndexed { index, block ->
                val marks = LineMarks.of(block)

                val isTitle =
                    index == 0 &&
                        marks.isHeading &&
                        named.startsWith(marks.text)

                !isTitle
            }
    }

    private fun contentsOf(root: Element): List<Element> {
        val headings = root.select(HEADINGS).map { it.text() }
        return root.select(LISTS).filter { isContents(it, headings) }
    }

    private fun isContents(list: Element, headings: List<String>): Boolean {
        val links = list.select(LINKS)

        return links.isNotEmpty() &&
            links.all { link -> isIntoPage(link) && headings.any { link.text() in it } } &&
            saysOnlyLinks(list)
    }

    private fun trailsOf(root: Element): List<Element> {
        val parts = root.select(ANY)
        val start = parts.indexOfFirst { PageWords.of(it.ownText()) >= PROSE_WORDS }
        return parts.take(start.coerceAtLeast(0)).filter { it.`is`(TRAILS) && isTrail(it) }
    }

    // A trail: two or more links and nothing else, each above the next, the last above this page.
    private fun isTrail(block: Element): Boolean {
        val links = block.select(LINKS)
        val path = links.map { it.absUrl("href") } + block.baseUri()

        return links.size >= LEAST_TRAIL &&
            path.zipWithNext().all { (above, below) -> isAbove(above, below) } &&
            block.select(HEADINGS).isEmpty() &&
            saysOnlyLinks(block)
    }

    private fun isNote(beside: Element): Boolean {
        val said = beside.clone().also { it.select(LINKS).remove() }.text()
        return beside.siblingElements().any { it.normalName() == PARAGRAPH } && PageWords.of(said) >= PROSE_WORDS
    }

    private fun saysOnlyLinks(block: Element): Boolean = block
        .select(ANY)
        .all { part -> part.ownText().none { it.isLetterOrDigit() } || part.closest(LINKS) != null }

    private fun isAbove(address: String, other: String): Boolean {
        val above = PageAddress.keyOf(address)
        return above.isNotEmpty() && PageAddress.keyOf(other).startsWith(above + ADDRESS_SEPARATOR)
    }

    private fun isIntoPage(link: Element): Boolean = nameOf(link.absUrl("href")) == nameOf(link.baseUri())

    private fun isOfPage(link: Element): Boolean {
        if (!isIntoPage(link)) return false

        return link.parent()?.ownText().isNullOrBlank() &&
            link.siblingElements().all { it.isBlock } &&
            link.closest(KEPT) == null
    }

    private fun nameOf(address: String): String = PageAddress.keyOf(address).substringAfterLast(ADDRESS_SEPARATOR)

    private fun proseOf(paragraphs: List<String>): Int = paragraphs
        .filterNot { ArticleBlocks.isLinks(it) }
        .map { PageWords.of(it) }
        .filter { it >= PROSE_WORDS }
        .sum()

    private companion object {
        // Chosen by hand on saved pages; larger values lose the short articles.
        const val MIN_WORDS = 80
        const val MIN_MAIN_WORDS = 30
        const val PROSE_WORDS = 6
        const val LEAST_TRAIL = 2
        const val MAIN = "main:not(main *), [role=main]:not(main *)"
        const val UNSAID = "[aria-hidden=true]"
        const val LABELLED = "[aria-label]:has($UNSAID:matches(\\S))"

        const val BLOCK_LINKS = "p > a[href], div > a[href], section > a[href], article > a[href], main > a[href]"

        const val KEPT = "h1, h2, h3, h4, h5, h6, li, dt, td, th"

        const val ADDRESS_SEPARATOR = '/'
        const val ANY = "*"
        const val TITLE = "title:not(svg title)"
        const val HEADINGS = "h1, h2, h3, h4, h5, h6"
        const val LINKS = "a[href]"
        const val LISTS = "ul, ol"
        const val TRAILS = "div, p, ul, ol"

        // Never match words in classes or ids ("cookie-recipe" is an article); hidden tab panels are text too.
        const val STANDARD = "nav, footer, [hidden]:not([role=tabpanel]), " +
            "[role=button]:not([href], [aria-expanded], :has(*)), [role=navigation], [role=banner], " +
            "[role=contentinfo], [role=search], [role=dialog], [role=alertdialog], [role=menu], [role=menubar], " +
            "[role=toolbar], [role=doc-toc], [itemtype$=BreadcrumbList]"

        const val PROGRAMS = ".sr-only, .visually-hidden, .mw-editsection, .navbox, .reflist, .noprint, " +
            ".vector-header-container, .vector-column-start, .vector-page-toolbar, .vector-dropdown, .vector-toc, " +
            ".vector-menu, .mw-portlet, .mw-jump-link, .catlinks, .printfooter, .mw-references-wrap, #p-lang-btn, " +
            "devsite-toc, devsite-feedback, devsite-bookmark, devsite-page-rating"

        const val CHROME = "$STANDARD, $PROGRAMS"

        const val BESIDE = "aside, [role=complementary], [role=alert]"
        const val PARAGRAPH = "p"
        const val TITLE_CHARS = 60
    }
}
