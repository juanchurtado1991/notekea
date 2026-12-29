package app.notekea.clips.data

import app.notekea.clips.domain.FetchedPage
import app.notekea.core.data.JvmAppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.web.domain.PageProblem
import kotlinx.coroutines.runBlocking
import java.net.InetAddress
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * What a clip may download and what it keeps of a page, with no network: addresses on this computer or its network,
 * and other schemes, are refused before any request; an article is taken out of its page, a home page is not one.
 */
class ClipAdaptersTest {
    private val fetcher = KtorPageFetcher(
        KtorPageFetcher.client(),
        JvmAppDispatchers()
    )
    private val extractor = ReadabilityArticleExtractor()

    @Test
    fun `local addresses and other schemes are never fetched`() = runBlocking {
        val refused = listOf(
            "http://localhost:8080/admin",
            "http://127.0.0.1/",
            "http://192.168.1.1/router",
            "http://10.0.0.5/",
            "http://[::1]/",
            "file:///etc/passwd",
            "ftp://example.com/file"
        ).map { (fetcher.fetch(url = it) as Outcome.Failure).error }

        assertEquals(
            List(size = 5) { PageProblem.LOCAL_ADDRESS } +
                List(2) { PageProblem.BAD_ADDRESS },
            refused
        )
    }

    @Test
    fun `an article keeps its title and paragraphs, without the menu, and a page with no article is told`() {
        val body = (1..6).joinToString("") {
            "<p>Paragraph $it of the article explains how sleep sorts what was learned during the day, " +
                "and why a short night makes memories weaker the next morning.</p>"
        }

        val page = "<html><head><title>Sleep and memory</title></head><body><nav><a href='/'>Home</a>" +
            "<a href='/about'>About</a></nav><article><h1>Sleep and memory</h1>$body</article>" +
            "<footer>© Example</footer></body></html>"

        val article = (
            extractor.extract(
                page = FetchedPage(URL, page)
            ) as Outcome.Success
        ).value

        val home = extractor.extract(
            FetchedPage(URL, "<html><body><a href='/'>Home</a></body></html>")
        )

        assertEquals(
            listOf<Any?>(
                "Sleep and memory",
                true,
                false,
                Outcome.Failure(PageProblem.NOT_ARTICLE)
            ),
            listOf(
                article.title,
                article.paragraphs.any {
                    "Paragraph 6" in it
                },
                article.text.contains("About"),
                home
            )
        )
    }

    // The developer's clip of a github.io playground, 2026-12-07: a page written in JavaScript has no article, and
    // the clip failed. What it says of itself for search engines and links is kept, each description once.
    @Test
    fun `a page with no article is read from what it says of itself`() {
        val page = "<html><head><title>Ghost playground</title>" +
            "<meta name='description' content='Interactive Ghost Serializer playground for Kotlin.'/>" +
            "<meta property='og:description' content='Interactive Ghost Serializer playground'/>" +
            "<script type='application/ld+json'>{\"description\": \"A live speed test in the browser.\"}" +
            "</script></head><body><div id='app'></div><script src='app.js'></script></body></html>"

        val read = extractor.extract(FetchedPage(URL, page))
        val article = (read as Outcome.Success).value

        assertEquals(
            listOf(
                "Interactive Ghost Serializer playground for Kotlin.",
                "A live speed test in the browser."
            ),
            article.paragraphs
        )
    }

    // The review of 2026-12-07: a login wall, with a form, is still no article, its site's tagline not kept.
    @Test
    fun `a page's own description is read however long it is`() {
        val text = "A live speed test. ".repeat(20_000)
        val page = "<html><head><script type='application/ld+json'>{\"description\": \"$text\"}</script></head>" +
            "<body></body></html>"

        val read = extractor.extract(FetchedPage(URL, page)) as Outcome.Success

        assertEquals(listOf(text.trim()), read.value.paragraphs)
    }

    @Test
    fun `a login page is no article, whatever it says of itself`() {
        val page = "<html><head><meta name='description' content='Where developers build software.'/></head>" +
            "<body><form><input name='login'/><button>Sign in</button></form></body></html>"

        assertEquals(
            Outcome.Failure(PageProblem.NOT_ARTICLE),
            extractor.extract(FetchedPage(URL, page))
        )
    }

    // Code review of 2026-11-11: an address checked public could turn local when looked up again to connect.
    // The Traceloop docs (2026-11-11): a short page had its menu taken for the article, and Mintlify writes paragraphs
    // as <span data-as="p">.
    @Test
    fun `a short docs page is read from its main, with its paragraphs written as spans, not its menu`() {
        val menu = (1..20).joinToString("") { "<li><a href=\"/docs/p$it\">Page $it</a></li>" }

        val code = "TRACELOOP_BASE_URL=https://api.axiom.co TRACELOOP_HEADERS=Authorization ".repeat(8)

        val html = "<html><head><title>Axiom</title></head><body><main><div id=\"sidebar\"><ul>$menu</ul></div>" +
            "<div id=\"content\"><h1>LLM Observability with Axiom</h1><span data-as=\"p\">Axiom is an observability " +
            "platform that natively supports OpenTelemetry, you just need to route the traces to its endpoint.</span>" +
            "<pre>$code</pre></div></main></body></html>"

        val article = ReadabilityArticleExtractor().extract(
            page = FetchedPage("https://x.com/docs/axiom", html)
        ) as Outcome.Success

        assertEquals(
            listOf(true, false),
            listOf(
                article
                    .value
                    .paragraphs
                    .any { it.startsWith("Axiom is an observability platform") },
                article.value.paragraphs.any { it == "Page 1" }
            )
        )
    }

    // The web exams of 2026-12-02: a price page streamed by React held its price in a hidden part at its end.
    @Test
    fun `a page React streams is read with the parts its script puts in place`() {
        val words = "This thermometer reads meat from minus fifty to three hundred degrees. "

        val html = "<html><head><title>Thermometer</title></head><body><main>" +
            "<template id=\"B:0\"></template></main><div hidden id=\"S:0\">" +
            "<p>It costs \$ 4.072 today in Mercado Libre.</p><p>${words.repeat(6)}</p></div>" +
            "<script>\$RC(\"B:0\",\"S:0\")</script></body></html>"

        val article = extractor.extract(
            page = FetchedPage(URL, html)
        ) as Outcome.Success

        assertEquals(
            true,
            article.value.paragraphs.any { paragraph ->
                "\$ 4.072" in paragraph
            }
        )
    }

    @Test
    fun `the lookup a request connects with refuses a host that turns local`() {
        var answers = 0

        val rebinding = LocalRefusingDns({ host ->
            answers++
            val address = if (answers == 1) "93.184.216.34" else "127.0.0.1"
            listOf(InetAddress.getByAddress(host, InetAddress.getByName(address).address))
        })

        val first = rebinding.lookup(hostname = "example.com").map { it.hostAddress }
        val second = runCatching { rebinding.lookup("example.com") }.exceptionOrNull()

        assertEquals(
            listOf<Any?>(listOf("93.184.216.34"), true),
            listOf(first, second is LocalRefusingDns.Refused)
        )
    }

    private companion object {
        const val URL = "https://example.com/sleep"
    }
}
