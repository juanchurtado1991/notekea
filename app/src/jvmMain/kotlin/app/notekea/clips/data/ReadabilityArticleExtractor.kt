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

    // A link alone in its block that leads to this page or a copy of it: "Back to top", "Edit", "View as Markdown".
    private fun isOfPage(link: Element): Boolean {
        if (nameOf(link.absUrl("href")) != nameOf(link.baseUri())) return false

        return link.parent()?.ownText().isNullOrBlank() &&
            link.siblingElements().all { it.isBlock } &&
            link.closest(KEPT) == null
    }

    private fun nameOf(address: String): String = PageAddress.keyOf(address).substringAfterLast('/')

    // The words in sentences, not in menu entries of a word or two.
    private fun proseOf(paragraphs: List<String>): Int = paragraphs
        .map { it.split(' ').size }
        .filter { it >= PROSE_WORDS }
        .sum()

    private companion object {
        const val MIN_WORDS = 80
        const val MIN_MAIN_WORDS = 30
        const val PROSE_WORDS = 6
        const val MAIN = "main, [role=main], #content, article"

        const val BLOCK_LINKS = "p > a[href], div > a[href], section > a[href], article > a[href], main > a[href]"

        // Where a link into the page is its words: a heading, an item, a table's cell.
        const val KEPT = "h1, h2, h3, h4, h5, h6, li, dt, td, th"

        // Menus, the trail of where the page is, its table of contents, banners: around the article, not of it.
        const val CHROME = "nav, aside, footer, [hidden], [role=button]:not([href], [aria-expanded], :has(*)), " +
            "[role=navigation], [role=banner], [role=complementary], [role=search], " +
            "[role=alert], #sidebar, [id*=sidebar], [id*=navigation], [class*=breadcrumb], " +
            "[aria-label*=breadcrumb i], .toc, #toc, [class*=table-of-contents], [class*=tableofcontents], " +
            "[class*=on-this-page], [id*=in-this-article], [class*=in-this-article], [class*=skip-link], " +
            "[class*=cookie], [class*=feedback], [class*=edit-this-page], .sr-only, .visually-hidden, " +
            "main header nav, .mw-editsection, .navbox, .reflist, .noprint, .vector-header-container, " +
            ".vector-column-start, .vector-page-toolbar, .vector-dropdown, .vector-toc, .vector-menu, " +
            ".mw-portlet, .mw-jump-link, .catlinks, .printfooter, .mw-references-wrap, #p-lang-btn, " +
            "devsite-toc, devsite-feedback, devsite-bookmark, devsite-page-rating"
        const val TITLE_CHARS = 60
    }
}
