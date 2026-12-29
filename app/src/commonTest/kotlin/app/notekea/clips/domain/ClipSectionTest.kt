package app.notekea.clips.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LlmError
import app.notekea.core.web.domain.PageProblem
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A docs page clipped with the pages it links under its path: which links count, and the folder with the page as index.
 */
class ClipSectionTest {
    private val engine = FakeLlmEngine().apply {
        readiness = Outcome.Failure(LlmError.NoModel)
    }

    @Test
    fun `the links under the page's folder count, the rest of the site, files and the page itself do not`() {
        val page = FetchedPage(
            "https://docs.example.com/docs/openllmetry/integrations/introduction",
            """
            <a href="/docs/openllmetry/integrations/axiom">Axiom</a>
            <a href="datadog">Datadog</a>
            <a href="https://docs.example.com/docs/openllmetry/integrations/axiom/">Axiom again</a>
            <a href="/docs/openllmetry/integrations/introduction#catalog">This page</a>
            <a href="/docs/openllmetry/tracing/annotations">Another section</a>
            <a href="https://elsewhere.com/docs/openllmetry/integrations/x">Another site</a>
            <a href="/docs/openllmetry/integrations/logo.png">A file</a>
            <a href="mailto:hi@example.com">Mail</a>
            """.trimIndent()
        )

        val links = SectionLinks.within(page.url, SectionLinks.linksIn(page))

        assertEquals(
            listOf(
                "https://docs.example.com/docs/openllmetry/integrations/",
                "https://docs.example.com/docs/openllmetry/integrations/axiom",
                "https://docs.example.com/docs/openllmetry/integrations/datadog"
            ),
            listOf(links.prefix) + links.urls
        )
    }

    @Test
    fun `at most thirty pages are taken, the rest counted as left out`() {
        val html = (1..34).joinToString("\n") { "<a href=\"/docs/a/page-$it\">$it</a>" }

        val page = FetchedPage("https://x.com/docs/a/intro", html)
        val all = SectionLinks.within(page.url, SectionLinks.linksIn(page))
        val links = all.capped(all.urls)

        assertEquals(
            30 to 4,
            links.urls.size to links.more
        )
    }

    @Test
    fun `each page is clipped in turn, one that is no article is skipped, and the page is their index`() = runTest {
        val clip = ClipWebPageUseCase(
            { url ->
                Outcome.Success(
                    FetchedPage(url, "<html>$url</html>")
                )
            },
            { page ->
                when {
                    page.url.endsWith("/empty") -> {
                        NOT_ARTICLE
                    }

                    else -> {
                        Outcome.Success(articleOf(page))
                    }
                }
            },
            engine,
            SupportCheck(engine)
        )

        val links = SectionLinks(
            "https://x.com/docs/",
            listOf("https://x.com/docs/axiom", "https://x.com/docs/empty", "https://x.com/docs/datadog"),
            0
        )

        val steps = ClipSectionUseCase(clipWebPage = clip)(
            "https://x.com/docs/overview",
            links
        ).toList()

        val done = steps.last() as SectionStep.Done

        val notes = WebClipSection.notesOf(done, "2026-11-11")

        assertEquals(
            listOf<Any?>(
                listOf(1, 2, 3, 4).map {
                    it - 1
                },
                listOf(
                    "web sources/Overview.md",
                    "web sources/overview/Axiom.md",
                    "web sources/overview/Datadog.md"
                ),
                true,
                true
            ),
            listOf(
                steps.filterIsInstance<SectionStep.Clipping>().map { it.done },
                notes.map { it.first.value },
                PAGES in notes.first().second,
                "- https://x.com/docs/empty" in notes.first().second
            )
        )
    }

    @Test
    fun `two pages of one title get two names`() {
        val clip = { title: String ->
            WebClip(
                "u",
                title,
                "",
                Article(title, listOf("t"))
            )
        }

        val notes = WebClipSection.notesOf(
            SectionStep.Done(
                clip("Docs"),
                listOf(clip("Setup"), clip("Setup")),
                emptyList()
            ),
            "2026-11-11"
        )

        assertEquals(
            listOf("web sources/Docs.md", "web sources/docs/Setup.md", "web sources/docs/Setup 2.md"),
            notes.map { it.first.value }
        )
    }

    @Test
    fun `the index lists each page with what the site says it is for, under what the section offers`() {
        val clip = { title: String, url: String ->
            WebClip(
                url,
                title,
                "",
                Article(title, listOf("t"))
            )
        }

        val notes = WebClipSection.notesOf(
            SectionStep.Done(
                clip("Docs", "https://x.com/docs"),
                listOf(clip("Axiom", "https://x.com/docs/axiom.md")),
                emptyList(),
                mapOf("https://x.com/docs/axiom.md" to "Axiom: Send traces to Axiom"),
                "Guides to send traces to observability platforms."
            ),
            "2026-11-11"
        )

        assertEquals(
            true,
            INDEXED in notes.first().second
        )
    }

    // Two pages of three with the same heading or the same command lost it, as the site's menu.
    @Test
    fun `what several pages say stays in each, and only the site's name leaves their titles`() {
        val pages = listOf("Docs", "Axiom", "Datadog").map { name ->
            val steps = (1..9).map { "Step $it" }
            val said = listOf("About $name.", "### Parameters", "```\nnpm install traces\n```") + steps
            WebClip("https://x.com/$name", "$name - Traces", "", Article(name, said))
        }

        val titled = WebClipSection.withoutSiteName(pages)

        assertEquals(
            listOf("Docs", "Axiom", "Datadog") to pages.map { it.article },
            titled.map { it.title } to titled.map { it.article }
        )
    }

    // The PHP manual's pages end in .php, and none was offered.
    @Test
    fun `the pages of a site written in PHP count, what its software serves to programs does not`() {
        val page = FetchedPage(
            "https://www.php.net/manual/en/ref.strings.php",
            "<a href='function.strlen.php'>strlen</a> <a href='function.trim.php'>trim</a> <a href='xmlrpc.php'>RSD</a>"
        )

        assertEquals(
            listOf("function.strlen.php", "function.trim.php"),
            SectionLinks.within(page.url, SectionLinks.linksIn(page)).urls.map { it.substringAfterLast('/') }
        )
    }

    private companion object {
        val NOT_ARTICLE = Outcome.Failure(PageProblem.NOT_ARTICLE)
        const val INDEXED = "## Pages\n\nGuides to send traces to observability platforms.\n\n" +
            "- [[docs/Axiom|Axiom]] ([page](https://x.com/docs/axiom.md)) — Send traces to Axiom"
        const val PAGES = "## Pages\n\n- [[overview/Axiom|Axiom]] ([page](https://x.com/docs/axiom))\n" +
            "- [[overview/Datadog|Datadog]] ([page](https://x.com/docs/datadog))"
    }
}
