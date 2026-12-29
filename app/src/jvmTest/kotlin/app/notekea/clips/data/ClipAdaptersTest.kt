package app.notekea.clips.data

import app.notekea.clips.domain.FetchedPage
import app.notekea.core.domain.Outcome
import app.notekea.core.web.domain.PageProblem
import java.net.InetAddress
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * What a clip keeps of a page, with no network: an article is taken out of its page, a home page is not one.
 */
class ClipAdaptersTest {
    private val extractor = HtmlArticleExtractor()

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

    // Readability kept the sentences of a page and lost what it is read for: 8 of 11 pages of the trial, 2026-12-28.
    @Test
    fun `a page that marks no main part keeps its prices, its table and who wrote each answer`() {
        val card = "<div><a href='/w/1'><div><span>1.009 €</span></div><div>38 m²</div><div>Britz</div></a></div>"
        val table = "<table><tr><th>Verein</th><th>Punkte</th></tr><tr><td>Union</td><td>31</td></tr></table>"
        val answer = "<dl><dt>Jörg</dt><dd>$SENTENCE</dd></dl>"
        val page = "<title>Mieten in Berlin | Heim</title><nav>Menü</nav><h1>Mieten in Berlin</h1>" +
            "<article>Eine Karte von vielen, mit ein paar Worten.</article><p>${SENTENCE.repeat(
                8
            )}</p>$card$table$answer"

        val text = textOf(page)

        assertEquals(
            listOf(true, true, true, true, true, false),
            listOf("1.009 €", "38 m²", "| Union | 31 |", "Jörg", "Eine Karte", "Menü").map { it in text }
        )
    }

    @Test
    fun `the main part is the marked one, unless the page's heading is elsewhere`() {
        val beside = "<div><p>Além disso, veja outras receitas de hoje.</p></div>"
        val main = "<p>${SENTENCE.repeat(8)}</p>"
        val held = textOf("<title>Bolo</title><main><h1>Bolo</h1>$main</main>$beside")
        val apart = textOf("<title>Bolo</title><h1>Bolo</h1><p>Rende 30 porções.</p><main>$main</main>")

        assertEquals(listOf(false, true), listOf("Além disso" in held, "30 porções" in apart))
    }

    @Test
    fun `a rating only drawn is read from its label, and one also written stays as written`() {
        val drawn = "<div role='img' aria-label='Note 4,6 sur 5'><span aria-hidden='true'>4,6 ★</span></div>"
        val written = "<div aria-label='Avis'><span aria-hidden='true'>★</span><p>695 avis reçus</p></div>"
        val text = textOf("<title>Crêpes</title><main><h1>Crêpes</h1><p>${SENTENCE.repeat(8)}</p>$drawn$written</main>")

        assertEquals(listOf(true, true), listOf("Note 4,6 sur 5" in text, "695 avis reçus" in text))
    }

    @Test
    fun `the title is the page's heading, without its site, however the site is parted from it`() {
        val titles = listOf(
            "<title>Tiramisù: ricetta con savoiardi - GialloZafferano</title><h1>Tiramisù</h1>",
            "<title>富士山 - Wikipedia</title><h1>富士山</h1>",
            "<title>Post logs / Newbie Corner / Arch Linux Forums</title><h1>Arch Linux</h1>"
        ).map { head ->
            (extractor.extract(FetchedPage(URL, "$head<p>${SENTENCE.repeat(12)}</p>")) as Outcome.Success).value.title
        }

        assertEquals(listOf("Tiramisù", "富士山", "Post logs / Newbie Corner / Arch Linux Forums"), titles)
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

    // The review of 2026-12-28: ASP.NET's WebForms and older SharePoint put a whole page in one form.
    @Test
    fun `an article written inside a form is read, without the form's fields`() {
        val html = "<html><head><title>Trámite de matrícula</title></head><body><form action='./default.aspx'>" +
            "<input type='hidden' name='__VIEWSTATE' value='dDwtMTA4'/><div><h1>Trámite de matrícula</h1>" +
            "<p>${"El plazo para entregar los documentos vence el 30 de enero. ".repeat(8)}</p>" +
            "<select><option>Elija una sede</option></select><button>Enviar</button></div></form></body></html>"

        val article = extractor.extract(FetchedPage(URL, html)) as Outcome.Success

        assertEquals(
            listOf(true, false, false),
            listOf("vence el 30 de enero", "Elija", "Enviar").map { it in article.value.paragraphs.joinToString() }
        )
    }

    // Counted by its spaces, prose in a script that writes none was a word or two, and its page no article.
    @Test
    fun `a short article is read in a script that writes no space between its words`() {
        val texts = listOf(
            "博物馆每周二至周日上午九点开放，下午五点停止入场。门票六十元，学生凭证件半价。周一闭馆，法定节假日除外。".repeat(4),
            "図書館は火曜日から日曜日まで、午前九時に開きます。貸出は一人五冊まで、期間は二週間です。".repeat(4),
            "พิพิธภัณฑ์เปิดทุกวันอังคารถึงวันอาทิตย์ตั้งแต่เก้าโมงเช้าถึงห้าโมงเย็น".repeat(4)
        )

        val read = texts.map { text ->
            val html = "<html><head><title>X</title></head><body><div><p>$text</p></div></body></html>"
            (extractor.extract(FetchedPage(URL, html)) as? Outcome.Success)?.value?.paragraphs
        }

        assertEquals(texts.map { listOf(it) }, read)
    }

    // Bootstrap's alerts, Starlight's asides and the tabs of a documentation page were lost in silence.
    @Test
    fun `the notes, warnings and other tabs of a text are read, not what stands beside it`() {
        val html = "<html><head><title>Installation</title></head><body>" +
            "<aside>Neuigkeiten der Woche aus unserem Haus, jeden Montag</aside><main><h1>Installation</h1>" +
            "<p>${"Das Programm braucht zwei Gigabyte Speicher. ".repeat(6)}</p>" +
            "<div class='alert' role='alert'>Achtung: vorher eine Sicherung der Daten anlegen.</div>" +
            "<aside><p>Hinweis: die alte Version bleibt daneben erhalten.</p></aside>" +
            "<aside><a href='/a'>Mehr dazu in unserem großen Ratgeber zur Installation</a></aside>" +
            "<div role='tabpanel'>brew install programm</div>" +
            "<div role='tabpanel' hidden>winget install programm</div><div hidden>Unsichtbar</div></main></body></html>"

        val text = (extractor.extract(FetchedPage(URL, html)) as Outcome.Success).value.text

        assertEquals(
            listOf(true, true, true, true, false, false, false),
            listOf("Achtung", "Hinweis", "brew", "winget", "Neuigkeiten", "Ratgeber", "Unsichtbar").map { it in text }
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

        val article = HtmlArticleExtractor().extract(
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

    // The chat gives the model a page's first characters: they were a shop's menu, its search and what else to read.
    @Test
    fun `an article begins at its heading, and what the site draws above it is said after`() {
        val prose = "Basilikum braucht in der Woche etwa vier Zentimeter Wasser, im Topf etwas mehr als im Beet."

        val page = "<html><head><title>Wie oft Basilikum gießen? | Gartenhaus</title></head><body><div>" +
            "<p>Ab 79 € liefern wir frei Haus.</p><ul><li><a href='/konto'>Mein Konto</a></li></ul>" +
            "<div><p>Neu: Tomaten im Winter</p></div></div>" +
            "<div><span>Kräuter</span><h1>Wie oft Basilikum gießen?</h1><p>$prose</p><h2>Im Topf</h2>" +
            (1..8).joinToString("") { "<p>$it. $prose</p>" } + "</div></body></html>"

        val blocks = textOf(page).split("\n\n")

        assertEquals(listOf(prose, "### Im Topf", "1. $prose"), blocks.take(3))
        assertEquals(
            listOf("Ab 79 € liefern wir frei Haus.", "Neu: Tomaten im Winter", "Kräuter"),
            blocks.takeLast(3)
        )
    }

    // A heading of a later part ("Reviews") is not where the article begins.
    @Test
    fun `a heading that comes after most of the text leaves the page in its order`() {
        val page = "<html><head><title>Reise</title></head><body>" +
            (1..8).joinToString("") { "<p>$it. Am Morgen fahren wir mit dem Schiff durch die erste Schleuse.</p>" } +
            "<div><h1>Bewertungen</h1><p>Sehr schön war die Fahrt am Morgen.</p></div></body></html>"

        val text = textOf(page)

        assertTrue(text.startsWith("1. Am Morgen"), text)
        assertTrue(text.endsWith("### Bewertungen\n\nSehr schön war die Fahrt am Morgen."), text)
    }

    // A browser moves the page's head into its body when a stray tag comes before it: the title was lost and said as
    // the article's first words.
    @Test
    fun `a title the browser left in the body is the title, and not a line of the article`() {
        val prose =
            (1..8).joinToString("") { "<p>$it. Der Turm wurde am Ufer des Flusses aus hellem Stein gebaut.</p>" }

        val page = "<html><head></head><body><div></div><title>Geschichte des Turms &nbsp;|&nbsp; Lissabon</title>" +
            "<svg><title>Menü</title></svg>$prose</body></html>"

        val article = (extractor.extract(FetchedPage(URL, page)) as Outcome.Success).value

        assertEquals("Geschichte des Turms", article.title)
        assertTrue(article.text.startsWith("1. Der Turm"), article.text)
    }

    private fun textOf(page: String): String = (extractor.extract(FetchedPage(URL, page)) as Outcome.Success).value.text

    private companion object {
        const val SENTENCE = "The page goes on with a sentence of its own that says something more. "
        const val URL = "https://example.com/sleep"
    }
}
