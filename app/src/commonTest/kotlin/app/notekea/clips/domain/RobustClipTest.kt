package app.notekea.clips.domain

import app.notekea.core.domain.Outcome
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * What a probe of fifteen real sites found (2026-11-13): the search for a section stopped on an empty link, a wiki's
 * article offered hundreds of other subjects, and a link written with ".." or left by a template became a page.
 */
class RobustClipTest {
    private fun fetcher(pages: Map<String, String>) = PageFetcher { url ->
        pages[url]?.let {
            Outcome.Success(
                value = FetchedPage(url = url, html = it)
            )
        }
            ?: Outcome.Failure(error = ClipError.Refused(status = 404))
    }

    private suspend fun found(url: String, html: String): List<String> {
        val section = FindSectionUseCase(fetcher = fetcher(mapOf(url to html)))(url = url)
        return (section as Outcome.Success).value.urls
    }

    @Test
    fun `an empty link, a stylesheet's address and a template's leftover are no pages, and dots are walked`() =
        runTest {
            val html = "<link rel=\"dns-prefetch\" href=\"/docs/fonts\"><a href=\"\">Top</a>" +
                "<a class=\"x\" href=\"/docs/a\">A</a><a href=\"/docs/b/../c\">C</a>" +
                "<a href=\"/docs/\\\\\">Broken</a><a href=\"/docs/{{ page }}\">Template</a>" +
                "<a href=\"./d\">D</a>"

            assertEquals(
                expected = listOf("https://x.com/docs/a", "https://x.com/docs/c", "https://x.com/docs/d"),
                actual = found(url = "https://x.com/docs/", html = html)
            )
        }

    // The code review of 2026-12-11: a quoted link with an anchor was dropped whole, and a ':' anywhere after the
    // scheme, a port's or a REST method's, was taken for a wiki's own page.
    @Test
    fun `links with anchors, a site on a port and a method's colon are pages`() = runTest {
        val html = "<a href=\"/docs/install#linux\">I</a><a href='/docs/b#x'>B</a>" +
            "<a href=\"/docs/v1/projects.locations:list\">L</a>"

        assertEquals(
            expected = listOf(
                "https://x.com:8443/docs/install",
                "https://x.com:8443/docs/b",
                "https://x.com:8443/docs/v1/projects.locations:list"
            ),
            actual = found(url = "https://x.com:8443/docs/", html = html)
        )
    }

    @Test
    fun `an encyclopedia's article has no section, a docs folder of many pages beside it has`() =
        runTest {
            val subjects =
                (1..80).joinToString(separator = "") { "<a href=\"/wiki/Subject_$it\">S</a>" }

            val wiki = subjects + "<a href=\"/wiki/Special:Random\">Random</a>"

            val handbook =
                (1..80).joinToString(separator = "") { "<a href=\"/docs/handbook/page-$it.html\">P</a>" }

            val counts = listOf(
                found(url = "https://x.org/wiki/Arepa", html = wiki).size,
                found(url = "https://x.org/docs/handbook/intro.html", html = handbook).size,
                found(
                    url = "https://x.org/wiki/Arepa",
                    html = "<a href=\"/wiki/Help:Contents\">Help</a><a href=\"/wiki/Corn\">Corn</a>"
                ).size
            )

            assertEquals(
                expected = listOf(0, SectionLinks.MAX_PAGES, 1),
                actual = counts
            )
        }

    // The developer's decision of 2026-12-02: a short Wikipedia article pasted to clip asked about the 15 it links.
    @Test
    fun `pages only linked beside a page in the site's first folder are its other subjects`() =
        runTest {
            val wiki = "<a href=\"/wiki/Corn\">Corn</a><a href=\"/wiki/Cheese\">Cheese</a>"
            val handbook = "<a href=\"/docs/handbook/types.html\">Types</a>"
            val guide = "<a href=\"/guide/install\">Install</a><a href=\"/guide/use\">Use</a>"
            val sitemap = "<urlset><url><loc>https://y.org/guide/install</loc></url></urlset>"

            // An article, a manual's page deeper in the site, a page with its pages under it, one the site's index
            // lists.
            val pages = mapOf(
                "https://x.org/wiki/Arepa" to wiki,
                "https://x.org/docs/handbook/intro.html" to handbook,
                "https://x.org/guide" to guide,
                "https://y.org/guide/intro" to guide
            )

            val site = fetcher(pages = pages + ("https://y.org/sitemap.xml" to sitemap))

            val others = pages.keys.map { url ->
                val section = FindSectionUseCase(fetcher = site)(url = url)
                (section as Outcome.Success).value.isOtherSubjects
            }

            assertEquals(
                expected = listOf(true, false, false, false),
                actual = others
            )
        }

    @Test
    fun `the links above an article and its buttons' words are left out, an index of links is kept`() {
        val article = ArticleBlocks.cleaned(
            blocks = listOf(
                "[Docs](https://x.com/docs)",
                "- [Guides](https://x.com/guides)\n- [Reference](https://x.com/reference)",
                "### Layouts Stay organized with collections Save and categorize content based on your preferences.",
                "Back to top",
                "Compose lays out [rows](https://x.com/rows) and columns.",
                "[Edit](https://github.com/x/edit)",
                "- [Rows](https://x.com/rows)"
            )
        )

        val index = ArticleBlocks.cleaned(
            blocks = listOf("- [Rows](https://x.com/rows)\n- [Columns](https://x.com/columns)")
        )

        assertEquals(
            expected = listOf(
                listOf(
                    "### Layouts",
                    "Compose lays out [rows](https://x.com/rows) and columns.",
                    "- [Rows](https://x.com/rows)"
                ),
                listOf("- [Rows](https://x.com/rows)\n- [Columns](https://x.com/columns)")
            ),
            actual = listOf(article, index)
        )
    }

    @Test
    fun `a note is named after its page, not after its site`() {
        assertEquals(
            expected = listOf("Create pages", "HTTPS – Advanced Administration Handbook", "| odd"),
            actual = listOf(
                ArticleBlocks.titleOf(title = "Create pages | Documentation | WordPress.org"),
                ArticleBlocks.titleOf(title = " HTTPS – Advanced Administration Handbook "),
                ArticleBlocks.titleOf(title = " | odd")
            )
        )
    }

    @Test
    fun `the whole documentation follows every level, past what a deep clip takes, and a list of links is known`() =
        runTest {
            // A chain five levels down, and a page that is a line for each of its six links.
            val chain = (0..5).associate { level ->
                val page =
                    if (level == 0) "https://x.com/docs/" else "https://x.com/docs/level-$level"

                page to "<a href=\"/docs/level-${level + 1}\">Next</a>"
            }

            val list =
                (1..6).joinToString(separator = "") { "<a href=\"/guide/page-$it\">Page $it</a> about it. " }

            val finder =
                FindSectionUseCase(fetcher = fetcher(chain + ("https://x.com/guide/" to list)))

            val deep = finder(
                url = "https://x.com/docs/",
                depth = SectionLinks.MAX_DEPTH
            ) as Outcome.Success

            val full = finder(
                url = "https://x.com/docs/",
                depth = SectionLinks.FULL_DEPTH,
                most = SectionLinks.MAX_FULL_PAGES
            ) as Outcome.Success

            val index = finder(url = "https://x.com/guide/") as Outcome.Success

            assertEquals(
                expected = listOf<Any>(3, 6, false, true),
                actual = listOf(
                    deep.value.urls.size,
                    full.value.urls.size,
                    deep.value.isIndex,
                    index.value.isIndex
                )
            )
        }
}
