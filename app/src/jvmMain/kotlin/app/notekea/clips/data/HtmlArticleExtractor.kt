package app.notekea.clips.data

import app.notekea.clips.domain.Article
import app.notekea.clips.domain.ArticleBlocks
import app.notekea.clips.domain.ArticleExtractor
import app.notekea.clips.domain.FetchedPage
import app.notekea.clips.domain.PageAddress
import app.notekea.core.domain.Outcome
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.web.domain.PageProblem
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import org.jsoup.parser.Tag

/**
 * [ArticleExtractor] by what the page itself marks: the text of its main part, or of the whole page without its menus,
 * with its lists, tables and data; a page with too little text to be an article ([MIN_WORDS]) gives what it says of
 * itself ([PageDescription]), and one with neither is not one.
 */
class HtmlArticleExtractor : ArticleExtractor {
    override fun extract(page: FetchedPage): Outcome<Article, PageProblem> {
        val document = Jsoup.parse(page.html, page.url)
        sayLabels(document)

        val title = titleOf(document)
        // What the page marks as its main part, unless its heading is elsewhere or it says nothing but links (a menu);
        // else the whole page.
        val hasHeading = document.selectFirst(HEADING) != null
        val marked = document.select(MAIN).firstOrNull { !hasHeading || it.selectFirst(HEADING) != null }
        val main = marked?.let { blocksOf(it, title) }.orEmpty()
        val isMarked = proseOf(main) > 0
        val found = if (isMarked) main else blocksOf(document.body(), title)
        val words = found.sumOf { PageWords.of(it) }
        val least = if (isMarked) MIN_MAIN_WORDS else MIN_WORDS

        // No article: what the page says of itself, an app or a home page; its few words are menus.
        val paragraphs = if (words < least) PageDescription.of(document) else found
        if (paragraphs.isEmpty()) return Outcome.Failure(PageProblem.NOT_ARTICLE)

        return Outcome.Success(
            Article(title.ifEmpty { paragraphs.first().take(TITLE_CHARS) }, paragraphs)
        )
    }

    // The page's own heading where its title, which names the site too, says it; else the title without the site.
    private fun titleOf(document: Document): String {
        // A browser moves a page's whole head into its body when a stray tag comes first: put back, as no text of it.
        document.selectFirst(TITLE)?.let { document.head().prependChild(it) }
        val title = document.title()

        return document
            .select(HEADING)
            .map { it.text() }
            .filter { it.isNotEmpty() && title.startsWith(it, true) }
            .maxByOrNull { it.length }
            ?: ArticleBlocks.titleOf(title)
    }

    // A rating drawn as text no reader is to say ("4.6" and its stars) is what its label says ("Rated 4.6 of 5").
    private fun sayLabels(document: Document) = document
        .select(LABELLED)
        .filter { part -> part.select(ANY).all { it.ownText().isBlank() || it.closest(UNSAID) != null } }
        .forEach { it.text(it.attr("aria-label")) }

    // The article as Markdown blocks, without what the page draws around it nor its title said again.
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
        val above = takenAbove(root)

        // The links above lead elsewhere in the site, as those above an article's first words do.
        val blocks = ArticleBlocks.cleaned(HtmlMarkdown.blocksOf(root)) +
            HtmlMarkdown.blocksOf(above).filterNot(ArticleBlocks::isLinks)

        return blocks
            .distinct()
            .filterIndexed { index, block ->
                val marks = LineMarks.of(block)

                val isTitle =
                    index == 0 &&
                        marks.isHeading &&
                        named.startsWith(marks.text)

                !isTitle
            }
    }

    // What [root] draws above its own heading (a site's top, a search, what else to read), taken out to be said after
    // the article: one begins at its heading, and what is above may still be its price or its date. Nothing when most
    // of what the page says is above: that heading comes late.
    private fun takenAbove(root: Element): Element {
        val taken = Element(Tag.valueOf(BLOCK), root.baseUri())
        val heading = root.select(HEADING).firstOrNull { it.hasText() }

        val above = generateSequence(heading) { it.parent() }
            .takeWhile { it !== root }
            .flatMap { it.previousElementSiblings() }
            .toList()
            .asReversed()

        val said = above.sumOf { wordsSaid(it) }
        if (said < wordsSaid(root) - said) taken.appendChildren(above)
        return taken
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
        val start = parts.indexOfFirst { PageWords.of(it.ownText()) >= PROSE_WORDS }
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

    // Something said beside the text that is part of it: it stands among its paragraphs, and says more than links do.
    private fun isNote(beside: Element): Boolean =
        beside.siblingElements().any { it.normalName() == PARAGRAPH } && wordsSaid(beside) >= PROSE_WORDS

    // The words of [part] that are not its links'.
    private fun wordsSaid(part: Element): Int {
        val said = part.clone().also { it.select(LINKS).remove() }
        return PageWords.of(said.text())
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
        .map { PageWords.of(it) }
        .filter { it >= PROSE_WORDS }
        .sum()

    private companion object {
        // Chosen by hand, and tried on the saved pages of docs/history.md, "Web pages read by a browser 2026-12-28":
        // from 40 to 80, from 10 to 30 and from 3 to 6 reads the same of them all, and more loses the short ones.
        const val MIN_WORDS = 80
        const val MIN_MAIN_WORDS = 30
        const val PROSE_WORDS = 6
        const val LEAST_TRAIL = 2
        const val MAIN = "main:not(main *), [role=main]:not(main *)"
        const val UNSAID = "[aria-hidden=true]"
        const val LABELLED = "[aria-label]:has($UNSAID:matches(\\S))"

        const val BLOCK_LINKS = "p > a[href], div > a[href], section > a[href], article > a[href], main > a[href]"

        // Where a link into the page is its words: a heading, an item, a table's cell.
        const val KEPT = "h1, h2, h3, h4, h5, h6, li, dt, td, th"

        const val ADDRESS_SEPARATOR = '/'
        const val ANY = "*"
        const val BLOCK = "div"
        const val TITLE = "title:not(svg title)"
        const val HEADING = "h1"
        const val HEADINGS = "h1, h2, h3, h4, h5, h6"
        const val LINKS = "a[href]"
        const val LISTS = "ul, ol"
        const val TRAILS = "div, p, ul, ol"

        // What HTML and ARIA themselves say is around the article: menus, the trail of where the page is, banners, its
        // table of contents. Never a word of a class or an id: "cookie-recipe" is the class of an article, and
        // other languages name their menus otherwise. The panel of a tab not chosen is hidden too, and is text (how to
        // install it on the other systems). A menu a page marks in none of these ways is kept: more text,
        // never less.
        const val STANDARD = "nav, footer, [hidden]:not([role=tabpanel]), " +
            "[role=button]:not([href], [aria-expanded], :has(*)), [role=navigation], [role=banner], " +
            "[role=contentinfo], [role=search], [role=dialog], [role=alertdialog], [role=menu], [role=menubar], " +
            "[role=toolbar], [role=doc-toc], [itemtype$=BreadcrumbList]"

        // The exact names two programs that write many sites give to their own parts, and the ones style libraries give
        // to text no one sees. Names of a program, the same in every language.
        const val PROGRAMS = ".sr-only, .visually-hidden, .mw-editsection, .navbox, .reflist, .noprint, " +
            ".vector-header-container, .vector-column-start, .vector-page-toolbar, .vector-dropdown, .vector-toc, " +
            ".vector-menu, .mw-portlet, .mw-jump-link, .catlinks, .printfooter, .mw-references-wrap, #p-lang-btn, " +
            "devsite-toc, devsite-feedback, devsite-bookmark, devsite-page-rating"

        const val CHROME = "$STANDARD, $PROGRAMS"

        // A site's own column, or a note or a warning of the text: where it stands tells them apart.
        const val BESIDE = "aside, [role=complementary], [role=alert]"
        const val PARAGRAPH = "p"
        const val TITLE_CHARS = 60
    }
}
