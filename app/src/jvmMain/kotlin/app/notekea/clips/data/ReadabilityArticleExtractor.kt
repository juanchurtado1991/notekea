package app.notekea.clips.data

import app.notekea.clips.domain.Article
import app.notekea.clips.domain.ArticleBlocks
import app.notekea.clips.domain.ArticleExtractor
import app.notekea.clips.domain.FetchedPage
import app.notekea.clips.domain.PageAddress
import app.notekea.core.domain.Outcome
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.web.domain.PageProblem
import net.dankito.readability4j.Readability4J
import org.jsoup.Jsoup
import org.jsoup.nodes.Element

/**
 * [ArticleExtractor] with Readability4J (Mozilla's Readability): the article's title and its paragraphs, headings and
 * list items as plain text; a page with too little text to be an article ([MIN_WORDS]) gives what it says of itself
 * ([PageDescription]), and one with neither is not one.
 */
class ReadabilityArticleExtractor : ArticleExtractor {
    override fun extract(page: FetchedPage): Outcome<Article, PageProblem> {
        val document = Jsoup.parse(page.html, page.url)
        StreamedParts.place(document)

        // Readability fails on some shop pages (a listing of 1 800 words threw); their <main> still holds the text.
        // It works on a copy: it takes the page apart as it reads.
        val parsed = try {
            Readability4J(page.url, document.clone()).parse()
        } catch (exception: Exception) {
            null
        }

        val read = parsed
            ?.content
            ?.let {
                blocksOf(
                    Jsoup.parse(it, page.url).body(),
                    parsed.title
                )
            }.orEmpty()

        // A short documentation page had Readability take its menu for the article; the page's <main> holds it.
        val main = document
            .selectFirst(MAIN)
            ?.let { blocksOf(it, parsed?.title) }
            .orEmpty()

        val isMainBetter = main.isNotEmpty() && proseOf(paragraphs = main) >= proseOf(read)

        val found = if (isMainBetter) main else read
        val words = found.sumOf { it.split(' ').size }
        val least = if (isMainBetter) MIN_MAIN_WORDS else MIN_WORDS

        // No article: what the page says of itself, an app or a home page; its few words are menus.
        val paragraphs = if (words < least) PageDescription.of(document) else found
        if (paragraphs.isEmpty()) return Outcome.Failure(PageProblem.NOT_ARTICLE)

        val title = parsed
            ?.title
            ?.let { ArticleBlocks.titleOf(it) }
            ?.takeIf { it.isNotEmpty() } ?: paragraphs.first().take(TITLE_CHARS)

        return Outcome.Success(
            Article(title, paragraphs)
        )
    }

    // The article as Markdown blocks, without what the page draws around it nor its title said again.
    private fun blocksOf(root: Element, title: String?): List<String> {
        root.select(CHROME).remove()
        contentsOf(root).forEach { it.remove() }
        trailsOf(root).forEach { it.remove() }

        root
            .select(BLOCK_LINKS)
            .filter { isOfPage(it) }
            .forEach { it.remove() }

        val named = title.orEmpty().trim()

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

    // The lists that only repeat the page's own headings as links to them: its table of contents, in any language. What
    // they say is still in the text once they are gone.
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

    // Where the page is in its site ("Docs / Guides"), said before the article begins. A link to a page above this one
    // is the article's own when it is alone or comes after its first words.
    private fun trailsOf(root: Element): List<Element> {
        val parts = root.select(ANY)
        val start = parts.indexOfFirst { it.ownText().split(' ').size >= PROSE_WORDS }
        return parts.take(start.coerceAtLeast(0)).filter { it.`is`(TRAILS) && isTrail(it) }
    }

    // Two links or more and nothing else, each to a page above the next's, the last above this one.
    private fun isTrail(block: Element): Boolean {
        val links = block.select(LINKS)
        val path = links.map { it.absUrl("href") } + block.baseUri()

        return links.size >= LEAST_TRAIL &&
            path.zipWithNext().all { (above, below) -> isAbove(above, below) } &&
            block.select(HEADINGS).isEmpty() &&
            saysOnlyLinks(block)
    }

    private fun saysOnlyLinks(block: Element): Boolean = block
        .select(ANY)
        .all { part -> part.ownText().none { it.isLetterOrDigit() } || part.closest(LINKS) != null }

    // "x.com/docs" is above "x.com/docs/theme".
    private fun isAbove(address: String, other: String): Boolean {
        val above = PageAddress.keyOf(address)
        return above.isNotEmpty() && PageAddress.keyOf(other).startsWith(above + ADDRESS_SEPARATOR)
    }

    private fun isIntoPage(link: Element): Boolean = nameOf(link.absUrl("href")) == nameOf(link.baseUri())

    // A link alone in its block that leads to this page or a copy of it: "Back to top", "Edit", "View as Markdown".
    private fun isOfPage(link: Element): Boolean {
        if (!isIntoPage(link)) return false

        return link.parent()?.ownText().isNullOrBlank() &&
            link.siblingElements().all { it.isBlock } &&
            link.closest(KEPT) == null
    }

    private fun nameOf(address: String): String = PageAddress.keyOf(address).substringAfterLast(ADDRESS_SEPARATOR)

    // The words in sentences, not in menu entries of a word or two nor in a menu's links.
    private fun proseOf(paragraphs: List<String>): Int = paragraphs
        .filterNot { ArticleBlocks.isLinks(it) }
        .map { it.split(' ').size }
        .filter { it >= PROSE_WORDS }
        .sum()

    private companion object {
        const val MIN_WORDS = 80
        const val MIN_MAIN_WORDS = 30
        const val PROSE_WORDS = 6
        const val LEAST_TRAIL = 1
        const val MAIN = "main, [role=main], #content, article"

        const val BLOCK_LINKS = "p > a[href], div > a[href], section > a[href], article > a[href], main > a[href]"

        // Where a link into the page is its words: a heading, an item, a table's cell.
        const val KEPT = "h1, h2, h3, h4, h5, h6, li, dt, td, th"

        const val ADDRESS_SEPARATOR = '/'
        const val ANY = "*"
        const val HEADINGS = "h1, h2, h3, h4, h5, h6"
        const val LINKS = "a[href]"
        const val LISTS = "ul, ol"
        const val TRAILS = "div, p, ul, ol"

        // What HTML and ARIA themselves say is around the article: menus, the trail of where the page is, banners, its
        // table of contents. Never a word of a class or an id: "cookie-recipe" is the class of an article, and
        // other languages name their menus otherwise. A menu a page marks in none of these ways is kept: more text,
        // never less.
        const val STANDARD = "nav, aside, footer, [hidden], [role=button]:not([href], [aria-expanded], :has(*)), " +
            "[role=navigation], [role=banner], [role=complementary], [role=contentinfo], [role=search], " +
            "[role=alert], [role=dialog], [role=alertdialog], [role=menu], [role=menubar], [role=toolbar], " +
            "[role=doc-toc], [itemtype$=BreadcrumbList]"

        // The exact names two programs that write many sites give to their own parts, and the ones style libraries give
        // to text no one sees. Names of a program, the same in every language.
        const val PROGRAMS = ".sr-only, .visually-hidden, .mw-editsection, .navbox, .reflist, .noprint, " +
            ".vector-header-container, .vector-column-start, .vector-page-toolbar, .vector-dropdown, .vector-toc, " +
            ".vector-menu, .mw-portlet, .mw-jump-link, .catlinks, .printfooter, .mw-references-wrap, #p-lang-btn, " +
            "devsite-toc, devsite-feedback, devsite-bookmark, devsite-page-rating"

        const val CHROME = "$STANDARD, $PROGRAMS, [class*=cookie], [class*=feedback], [id*=sidebar]"
        const val TITLE_CHARS = 60
    }
}
