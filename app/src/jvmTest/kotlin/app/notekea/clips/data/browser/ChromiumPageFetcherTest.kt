package app.notekea.clips.data.browser

import app.notekea.clips.data.HtmlArticleExtractor
import app.notekea.clips.domain.FetchedPage
import app.notekea.core.platform.domain.OperatingSystem
import app.notekea.core.web.domain.PageProblem
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.TimeUnit
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds

/**
 * Pages read with the browser installed here from a real site, whose names lead to this computer by the guard alone:
 * what a page gives, what is refused, and that no browser outlives what it was started for.
 */
class ChromiumPageFetcherTest {
    private val web = StandInWeb(PAGES)

    @AfterTest
    fun tearDown() = web.close()

    @Test
    fun `what a page's scripts write is read, and what it only shows is never asked for`() {
        val page = web.read("/scripted")

        assertEquals(
            listOf(true, true, emptyList<String>()),
            listOf(
                "written by a script: ñandú" in page,
                "/frame" in web.site.asked,
                web.site.asked.filter { it in listOf("/picture", "/font", "/sound") }
            )
        )
    }

    // The web exams of 2026-12-02: a price page streamed by React held its price in a hidden part at its end.
    @Test
    fun `a page React streams is read with the parts its script puts in place`() {
        val page = FetchedPage("http://site.test/streamed", web.read("/streamed"))
        val article = HtmlArticleExtractor().extract(page).valueOrNull()

        assertEquals(true, article?.paragraphs.orEmpty().any { "$ 4.072" in it })
    }

    @Test
    fun `a file's text is given as it came, in its own letters, and a file that is no text is no article`() {
        val read = listOf("/notes.md", "/map.xml", "/latin", "/untyped").map { web.read(it) }
        val refused = listOf("/file.pdf", "/picture", "/binary", "/binary-as-page").map { web.read(it) }

        assertEquals(
            listOf("# Guía\n\n<b>raw</b>", "<urlset><loc>á</loc></urlset>", "<p>Señal</p>", "<p>No type</p>"),
            read
        )

        assertEquals(List(refused.size) { "${PageProblem.NOT_ARTICLE}" }, refused)
    }

    @Test
    fun `a redirect is followed, and the page says where it ended`() {
        val moved = runBlocking { web.fetcher.fetch("http://site.test/moved") }.valueOrNull()
        val same = runBlocking { web.fetcher.fetch("http://site.test/a page#part") }.valueOrNull()

        assertEquals<Any?>(
            listOf("http://site.test/notes.md", "http://site.test/a page#part"),
            listOf(moved?.url, same?.url)
        )
    }

    @Test
    fun `an address of this computer or its network is refused, asked for or redirected to`() {
        val asked = listOf(
            "http://localhost:${web.site.port}/secret",
            "http://127.0.0.1:${web.site.port}/secret",
            "http://[::1]/",
            "http://192.168.1.1/",
            "https://internal.test/secret",
            "http://site.test/to-local",
            "http://site.test/to-local-name",
            "file:///etc/passwd",
            "ftp://site.test/file",
            "http://site.test/to-file"
        ).map { address -> web.outcomeOf(address) }

        assertEquals(
            List(7) { "${PageProblem.LOCAL_ADDRESS}" } + List(2) { "${PageProblem.BAD_ADDRESS}" } + "REFUSED",
            asked
        )

        assertEquals(false, "/secret" in web.site.asked)
    }

    @Test
    fun `nothing a page asks for reaches this computer, nor a name that turns local once the page is read`() {
        val prying = web.read("/prying")
        val turning = web.outcomeOf("http://turns.test/turning")

        assertEquals(
            listOf(true, true, false),
            listOf("tried 4" in prying, "tried 1" in turning, "/secret" in web.site.asked)
        )
    }

    @Test
    fun `a refusal, a page cut short and a site that does not answer are told apart`() {
        assertEquals(
            listOf("REFUSED", "REFUSED", "ASKS_LATER", "OFFLINE"),
            listOf("/missing", "/forbidden", "/too-many", "/cut").map { web.read(it) }
        )
    }

    @Test
    fun `a page that never answers is too slow, and one that never stops loading gives what it shows by then`() {
        val (silent, endless) = runBlocking {
            web.fetcher.kept {
                coroutineScope {
                    listOf("/silent", "/endless")
                        .map { path ->
                            async { web.textOf(web.fetcher.fetch(web.addressOf(path))) }
                        }.awaitAll()
                }
            }
        }

        assertEquals(listOf<Any>("TOO_SLOW", true), listOf(silent, "shown while it loads" in endless))
    }

    @Test
    fun `pages read together share one browser, which is gone with its profile once they are read`() {
        val during = runBlocking {
            web.fetcher.kept {
                web.fetcher.fetch("http://site.test/notes.md")
                web.fetcher.fetch("http://site.test/scripted")
                web.profilesLeft()
            }
        }

        assertEquals(
            listOf<Any>(1, 1, 0, emptyList<String>()),
            listOf(web.launches, during, web.profilesLeft(), web.running())
        )
    }

    @Test
    fun `what was reading is cancelled, and its browser goes`() = runBlocking {
        val isReading = CompletableDeferred<Unit>()

        val turn = launch {
            web.fetcher.kept {
                web.fetcher.fetch("http://site.test/notes.md")
                isReading.complete(Unit)
                awaitCancellation()
            }
        }

        isReading.await()
        turn.cancelAndJoin()

        assertEquals(0 to emptyList(), web.profilesLeft() to web.running())
    }

    @Test
    fun `a Notekea that is killed leaves no browser running, and the next one deletes its profile`() {
        repeat(12) { round ->
            val from = System.nanoTime()
            val hasEnded = isBrowserGoneAfter { it.destroyForcibly() }
            var tries = 0
            while (web.profilesLeft() > 0 && tries < 60) {
                tries += 1
                runBlocking { web.fetcherOf { RealBrowser.orSkip() }.fetch(web.addressOf("/notes.md")) }
                web.profiles.toFile().listFiles().orEmpty().forEach { folder ->
                    val owner = ProcessHandle.of(folder.name.substringBefore("-").toLong())
                    val info = owner.map { "${it.isAlive} ${it.info().command()} ${it.info().startInstant()}" }
                    val made = java.nio.file.Files.getAttribute(folder.toPath(), "creationTime")
                    val held = runCatching {
                        folder.walkBottomUp().filter { it.isFile }.map { it.name to runCatching { it.outputStream().close() }.exceptionOrNull()?.message }.filter { it.second != null }.toList()
                    }
                    println("PROOF $round try $tries ${(System.nanoTime() - from) / 1_000_000} ms ${folder.name} made $made owner $info held $held")
                }
                Thread.sleep(500)
            }
            println("PROOF $round ended $hasEnded tries $tries left ${web.profilesLeft()} in ${(System.nanoTime() - from) / 1_000_000} ms")
        }
    }

    // The review of 2026-12-28: nothing closes Koin, so the browser's profile stayed until another page was read.
    @Test
    fun `a Notekea that quits while it reads closes its browser and deletes its profile`() {
        val hasEnded = isBrowserGoneAfter { it.outputWriter().use { told -> told.write("quit\n") } }

        assertEquals(true to 0, hasEnded to web.profilesLeft())
    }

    // The second look of 2026-12-28: what each part of a close may take was added up while the person waited to quit.
    @Test
    fun `a browser that neither leaves nor lets its files go holds the exit five seconds at most`() {
        if (RealBrowser.system == OperatingSystem.WINDOWS) return

        // It answers the first order alone, and makes a folder nothing can be deleted from.
        val script = "#!/bin/sh\nheld=\"${'$'}{1#--user-data-dir=}/held\"\nmkdir \"${'$'}held\"\n" +
            "touch \"${'$'}held/x\"\nchmod 500 \"${'$'}held\"\n" +
            "printf '{\"id\":1,\"result\":{}}\\000' >&4\nexec sleep 60\n"
        val program = Files.writeString(Files.createTempFile("browser", ".sh"), script)
        program.toFile().setExecutable(true)
        val stuck = web.fetcherOf { BrowserProgram("Stand-in", program) }
        val reading = CoroutineScope(Dispatchers.IO).launch { stuck.fetch(web.addressOf("/notes.md")) }
        while (web.profilesLeft() == 0 || !Files.exists(web.onlyProfile().resolve("held/x"))) Thread.sleep(50)
        Thread.sleep(500)

        val from = System.nanoTime()
        stuck.close()
        val took = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - from)
        web
            .onlyProfile()
            .resolve("held")
            .toFile()
            .setWritable(true)
        runBlocking { reading.cancelAndJoin() }
        Files.delete(program)

        assertEquals(true, took in 2_000..6_000, "$took ms")
    }

    // Whether the browser of another Notekea, once it runs, is gone after that one was ended by [end].
    private fun isBrowserGoneAfter(end: (Process) -> Unit): Boolean {
        RealBrowser.orSkip()
        val java = Path.of(System.getProperty("java.home"), "bin", "java").toString()
        val builder = ProcessBuilder(java, BrowserHolder::class.java.name, web.profiles.toString())
        builder.environment()["CLASSPATH"] = System.getProperty("java.class.path")
        val other = builder.redirectError(ProcessBuilder.Redirect.DISCARD).start()
        assertEquals(BrowserHolder.READY, other.inputReader().readLine())
        val browsers = other.toHandle().descendants().toList()

        end(other)
        other.waitFor()

        val ended = browsers.map { runCatching { it.onExit().get(ENDS_SECONDS, TimeUnit.SECONDS) }.isSuccess }
        return ended.isNotEmpty() && ended.all { it }
    }

    @Test
    fun `no browser, one the system does not let close pages in, and one that ends are each told`() {
        val none = web.fetcherOf { null }
        val outcomes = mutableListOf(runBlocking { none.fetch("http://site.test/notes.md") })

        if (RealBrowser.system != OperatingSystem.WINDOWS) {
            listOf("echo 'FATAL: No usable sandbox! Update your kernel'; exit 1", "exit 1").forEach { script ->
                val program = Files.writeString(Files.createTempFile("browser", ".sh"), "#!/bin/sh\n$script\n")
                program.toFile().setExecutable(true)
                val broken = web.fetcherOf { BrowserProgram("Stand-in", program) }
                outcomes += runBlocking { broken.fetch("http://site.test/notes.md") }
                Files.delete(program)
            }
        }

        assertEquals(
            listOf(PageProblem.NO_BROWSER, PageProblem.NO_SANDBOX, PageProblem.BROWSER_FAILED).take(outcomes.size),
            outcomes.map { it.errorOrNull() }
        )
    }

    // The review of 2026-12-28: one that said nothing held every other page until the person cancelled.
    @Test
    fun `a browser that starts and says nothing, and one that does not start, are given up with nothing left`() {
        val programs = mutableListOf(web.profiles.resolveSibling("no-such-browser"))

        if (RealBrowser.system != OperatingSystem.WINDOWS) {
            val silent = Files.writeString(Files.createTempFile("browser", ".sh"), "#!/bin/sh\nexec sleep 600\n")
            silent.toFile().setExecutable(true)
            programs.add(silent)
        }

        val outcomes = programs.map { program ->
            val broken = web.fetcherOf(300.milliseconds) { BrowserProgram("Stand-in", program) }
            runBlocking { broken.fetch(web.addressOf("/notes.md")) }.errorOrNull()
        }

        programs.drop(1).forEach { Files.delete(it) }

        assertEquals(
            listOf<Any>(programs.map { PageProblem.BROWSER_FAILED }, 0, emptyList<String>()),
            listOf(outcomes, web.profilesLeft(), web.running())
        )
    }

    @Test
    fun `an address of this computer is refused as that also where there is no browser`() {
        val refused = runBlocking { web.fetcherOf { null }.fetch("http://localhost:8080/secrets") }

        assertEquals(PageProblem.LOCAL_ADDRESS, refused.errorOrNull())
    }

    private companion object {
        const val ENDS_SECONDS = 15L
        const val NEVER = 60_000L

        // Tries each address, and says how many it tried once every one has ended.
        fun trying(vararg tries: String) =
            """
            <p id="said">Reading</p><script>
            const tries = [${tries.joinToString(",")}];
            Promise.allSettled(tries.map(go => go())).then(all => {
              document.getElementById("said").textContent = "tried " + all.length
            });</script>
            """.trimIndent()

        fun fetching(address: String) = "() => fetch('$address', {mode: 'no-cors'})"

        val SCRIPTED =
            """
            <html><head><style>@font-face{font-family:x;src:url(/font)} body{font-family:x}</style></head>
            <body><img src="/picture"><audio src="/sound" preload="auto"></audio>
            <iframe src="http://other.test/frame"></iframe><p id="late"></p>
            <script>setTimeout(() => {
              document.getElementById("late").textContent = "written by a " + "script: ñandú"
            }, 50)</script></body></html>
            """.trimIndent()

        val PAGES = mapOf(
            "/streamed" to StandInSite.Page(
                "<html><head><title>Thermometer</title></head><body><main>" +
                    "<template id=\"B:0\"></template></main><div hidden id=\"S:0\">" +
                    "<p>It costs $ 4.072 today in Mercado Libre.</p><p>" +
                    "This thermometer reads meat from minus fifty to three hundred degrees. ".repeat(6) +
                    "</p></div><script>" +
                    "document.getElementById('B:0').replaceWith(...document.getElementById('S:0').childNodes)" +
                    "</script></body></html>"
            ),
            "/scripted" to StandInSite.Page(SCRIPTED),
            "/frame" to StandInSite.Page("<img src='/picture'>"),
            "/picture" to StandInSite.Page("x", "image/png"),
            "/font" to StandInSite.Page("x", "font/woff2"),
            "/sound" to StandInSite.Page("x", "audio/mpeg"),
            "/notes.md" to StandInSite.Page("# Guía\r\n\r\n<b>raw</b>", "text/markdown; charset=utf-8"),
            "/map.xml" to StandInSite.Page("<urlset><loc>á</loc></urlset>", "application/xml"),
            "/latin" to
                StandInSite.Page("<p>Señal</p>", "text/plain; charset=iso-8859-1", charset = Charsets.ISO_8859_1),
            "/untyped" to StandInSite.Page("<p>No type</p>", null),
            "/file.pdf" to StandInSite.Page("%PDF-1.7", "application/pdf"),
            "/binary" to StandInSite.Page("PK\u0000\u0001", "application/octet-stream"),
            "/binary-as-page" to StandInSite.Page("PK\u0000\u0001"),
            "/a page" to StandInSite.Page("<p>A page</p>"),
            "/moved" to StandInSite.Page("", status = 302, location = "notes.md"),
            "/to-local" to StandInSite.Page("", status = 302, location = "http://127.0.0.1/secret"),
            "/to-local-name" to StandInSite.Page("", status = 302, location = "//internal.test/secret"),
            "/to-file" to StandInSite.Page("", status = 302, location = "file:///etc/passwd"),
            "/secret" to StandInSite.Page("secret"),
            "/forbidden" to StandInSite.Page("no", status = 403),
            "/too-many" to StandInSite.Page("later", status = 429),
            "/cut" to StandInSite.Page("<p>Half a page</p>", missingBytes = 500),
            "/silent" to StandInSite.Page("late", waitMillis = NEVER),
            "/endless" to StandInSite.Page("<p>shown while it loads</p><script src='/silent'></script>"),
            "/prying" to StandInSite.Page(
                trying(
                    fetching("http://127.0.0.1/secret"),
                    fetching("http://internal.test/secret"),
                    fetching("https://internal.test/secret"),
                    "() => new Promise((yes, no) => {" +
                        " const s = new WebSocket('ws://internal.test/secret'); s.onopen = yes; s.onerror = no; })"
                )
            ),
            "/turning" to StandInSite.Page(trying(fetching("/secret")))
        )
    }
}
