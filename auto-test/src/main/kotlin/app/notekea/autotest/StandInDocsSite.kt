package app.notekea.autotest

import app.notekea.clips.domain.FetchedPage
import app.notekea.clips.domain.PageFetcher
import app.notekea.core.domain.Outcome
import app.notekea.core.web.domain.PageProblem

/**
 * The web, in a case: a documentation site of [PAGES] pages at [ADDRESS] answered from memory, so clipping a section
 * needs no network, though not while the case has no [browser]; every other address goes to the [real] fetcher, which refuses this computer's addresses.
 */
class StandInDocsSite(
    private val real: PageFetcher,
    private val browser: StandInBrowser
) : PageFetcher {
    override suspend fun fetch(url: String): Outcome<FetchedPage, PageProblem> {
        if (!url.startsWith(ORIGIN)) return real.fetch(url)
        if (browser.isMissing) return Outcome.Failure(PageProblem.NO_BROWSER)
        val name = url.removePrefix("$ORIGIN/guide/")

        val html = when {
            name == INTRO -> pageOf(
                "Intro",
                (1..PAGES).joinToString("\n") { "<a href=\"/guide/page-$it\">Page $it</a>" }
            )

            name == WATCH -> pageOf(
                title = "Watch",
                links = ""
            ).replace(
                "</main>",
                "<iframe src=\"https://www.youtube.com/embed/$VIDEO_ID\" title=\"$VIDEO_TITLE\"></iframe></main>"
            )

            PAGE.matches(name) -> pageOf(
                "Page ${name.removePrefix("page-")}",
                ""
            )

            else -> return Outcome.Failure(PageProblem.REFUSED)
        }

        return Outcome.Success(
            FetchedPage(url, html)
        )
    }

    private fun pageOf(title: String, links: String): String =
        "<html><head><title>$title</title></head><body><nav>$links</nav><main><h1>$title</h1>" +
            "<p>$title explains one part of the guide in sentences long enough to be read as an article. $PROSE</p>" +
            "<p>$PROSE</p></main></body></html>"

    companion object {
        const val PAGES = 34
        private const val ORIGIN = "https://docs.notekea.example"
        private const val INTRO = "intro"
        const val ADDRESS = "$ORIGIN/guide/$INTRO"
        private const val WATCH = "watch"

        // A page that plays a YouTube video (4.9-05), kept under Videos when it is clipped.
        const val VIDEO_ADDRESS = "$ORIGIN/guide/$WATCH"
        const val VIDEO_ID = "dQw4w9WgXcQ"
        const val VIDEO_TITLE = "Making arepas"
        private val PAGE = Regex("page-\\d+")

        private const val PROSE = "Each step is written out with what it does and why it matters, so a reader " +
            "who follows it from the start finds the same result at the end, and a reader who skips ahead still " +
            "knows which earlier step to read again when something does not look as described here."
    }
}
