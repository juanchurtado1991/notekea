package app.notekea.clips.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.web.domain.PageProblem
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Where a docs page's section comes from: llms.txt, then sitemap.xml, then the page's links; news is never a section.
 */
class SectionSourcesTest {
    private fun fetcher(pages: Map<String, String>) = PageFetcher { url ->
        pages[url]?.let {
            Outcome.Success(
                FetchedPage(url, it)
            )
        }
            ?: Outcome.Failure(PageProblem.REFUSED)
    }

    @Test
    fun `llms txt above the page is read first, its Markdown pages under the page's folder`() = runTest {
        val pages = mapOf(
            "https://x.com/docs/integrations/introduction" to "<a href=\"/docs/integrations/axiom\">Axiom</a>",
            "https://x.com/docs/llms.txt" to
                "# Docs\n\n- [Axiom](https://x.com/docs/integrations/axiom.md): Axiom\n" +
                "- [Tracing](https://x.com/docs/tracing/intro.md): Tracing",
            "https://x.com/docs/sitemap.xml" to
                "<urlset><url><loc>https://x.com/docs/integrations/other</loc></url></urlset>"
        )

        val found = findSectionWith(fetcher(pages))("https://x.com/docs/integrations/introduction")

        assertEquals(
            listOf("https://x.com/docs/integrations/axiom.md"),
            (found as Outcome.Success).value.urls
        )
    }

    @Test
    fun `without llms txt the sitemap is read, and without either the page's links`() = runTest {
        val page = "https://x.com/develop"

        val html = "<a href=/develop/ui>UI</a> <a href=/develop/xr>XR</a> <a href=/studio>Studio</a>"

        val fromSitemap = findSectionWith(
            fetcher(
                mapOf(
                    page to html,
                    "https://x.com/sitemap.xml" to "<urlset><url><loc>https://x.com/develop/ui</loc></url></urlset>"
                )
            )
        )(url = page) as Outcome.Success

        val alone = fetcher(mapOf(page to html))
        val fromLinks = findSectionWith(alone)(url = page) as Outcome.Success

        assertEquals(
            listOf(
                listOf("https://x.com/develop/ui"),
                listOf("https://x.com/develop/ui", "https://x.com/develop/xr")
            ),
            listOf(fromSitemap.value.urls, fromLinks.value.urls)
        )
    }

    // Kotlin's documentation, read with a browser: its folder opens on a page of its own, by a script.
    @Test
    fun `a folder that opens on a page of its own is the section, without that page again, and a site's root is not`() =
        runTest {
            val listed = listOf("docs/home.html", "docs/flows.html", "es/uno.html", "es/home.html")

            val find = findSectionWith { url ->
                when (url) {
                    "https://x.com/docs/" -> Outcome.Success(FetchedPage("https://x.com/docs/home.html", "<p>Home</p>"))

                    "https://x.com/" -> Outcome.Success(FetchedPage("https://x.com/es/home.html", "<p>Inicio</p>"))

                    "https://x.com/sitemap.xml" -> Outcome.Success(
                        FetchedPage(url, "<urlset>" + listed.joinToString("") { "<loc>https://x.com/$it</loc>" })
                    )

                    else -> Outcome.Failure(PageProblem.REFUSED)
                }
            }

            val found = listOf("https://x.com/docs/", "https://x.com/").map { find(it).valueOrNull()?.urls }

            assertEquals(listOf(listOf("https://x.com/docs/flows.html"), emptyList()), found)
        }

    @Test
    fun `the pages beside one that says when it was published are not its section unless clipped as one`() = runTest {
        val shared = "<meta property=\"article:published_time\" content=\"2026-11-11\">"
        val searched = "<script type=\"application/ld+json\">{\"datePublished\": \"2026-11-11\"}</script>"

        val pages = mapOf(
            "https://x.com/2026/11/11/eeuu/story" to "$shared<a href=\"/2026/11/11/eeuu/other-story\">Other</a>",
            "https://x.com/es/news/story/" to "$searched<a href=\"/es/news/other-story/\">Other</a>",
            "https://x.com/aktuelles/story" to "$shared<a href=\"/aktuelles/other-story\">Other</a>",
            "https://x.com/manual" to "$shared<a href=\"/manual/install\">Install</a>"
        )

        val sitemap = "<urlset><url><loc>https://x.com/es/news/other-story/</loc></url></urlset>"
        val site = fetcher(pages + ("https://x.com/sitemap.xml" to sitemap))

        val counts = pages.keys.map { url ->
            val section = findSectionWith(site)(url)
            (section as Outcome.Success).value.urls.size
        }

        val clipped = findSectionWith(site)(pages.keys.first(), isClipped = true) as Outcome.Success

        assertEquals(
            listOf(0, 0, 0, 1) to 1,
            counts to clipped.value.urls.size
        )
    }

    @Test
    fun `a manual that keeps hundreds of pages in one folder is its section, the first thirty of them`() = runTest {
        val url = "https://x.com/docs/handbook/intro"
        val html = (1..250).joinToString("") { "<a href=\"/docs/handbook/page-$it\">P</a>" }
        val section = findSectionWith(fetcher(mapOf(url to html)))(url) as Outcome.Success

        assertEquals(
            listOf(30, 220),
            listOf(section.value.urls.size, section.value.more)
        )
    }

    @Test
    fun `a page's Markdown copy is read without its comments, frontmatter or the site's index note`() {
        val article = MarkdownArticle.of(
            "---\ntitle: Assert\n---\n> ## Documentation Index\n> Fetch it at https://x.com/llms.txt\n\n" +
                "# Assert\n\n<!--introduced_in=v0.1.21-->\n\nThe assert module provides a set of assertion functions " +
                "for verifying invariants in your code.\n\n```js\nassert.ok(true)\n\nassert.ok(1)\n```"
        )

        assertEquals(
            "Assert" to listOf(
                "The assert module provides a set of assertion functions for verifying invariants in your code.",
                "```js\nassert.ok(true)\n\nassert.ok(1)\n```"
            ),
            article?.title to article?.paragraphs
        )
    }

    @Test
    fun `more pages than can be clipped keep the closest to the page, and the index says what each is for`() = runTest {
        val urls = (1..40).map { "https://x.com/docs/page-$it" } + ANDROID

        val links = SectionLinks(
            "https://x.com/docs/",
            urls,
            0,
            mapOf(ANDROID to "Android: Kotlin for Android apps")
        )

        val embedder = app.notekea.core.embedding.domain
            .FakeTextEmbedder()

        val ranked = SectionRanker(textEmbedder = embedder).ranked(
            FetchedPage(
                "https://x.com/docs/android",
                "<title>Android</title>"
            ),
            links
        )

        val capped = links.capped(ranked ?: urls)

        assertEquals(
            listOf<Any?>(ANDROID, true, 30, 11),
            listOf(
                ranked?.first(),
                ANDROID in capped.urls,
                capped.urls.size,
                capped.more
            )
        )
    }

    @Test
    fun `the closest thirty are the default, and all of them stay at hand for whoever asks`() {
        val urls = (1..34).map { "https://x.com/docs/p$it" }

        val capped = SectionLinks(
            prefix = "https://x.com/docs/",
            urls = urls,
            more = 0
        ).capped(urls.reversed())

        val every = capped.everyPage()

        assertEquals(
            listOf(30, 4, 34, 0),
            listOf(capped.urls.size, capped.rest.size, every.urls.size, every.more)
        )
    }

    private companion object {
        const val ANDROID = "https://x.com/docs/android-overview"
    }
}
