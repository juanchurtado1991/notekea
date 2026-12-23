package app.notekea.clips.data

import app.notekea.core.data.JvmAppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.web.domain.PageProblem
import io.ktor.client.HttpClient
import io.ktor.client.engine.ProxyBuilder
import io.ktor.client.engine.http
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import kotlinx.coroutines.runBlocking
import java.net.InetAddress
import java.net.ServerSocket
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.concurrent.thread
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** What a site's answer is taken for, sent byte by byte by a proxy on this computer: nothing leaves it. */
class KtorPageFetcherTest {
    private val proxy = ServerSocket(0, 0, InetAddress.getLoopbackAddress())
    private var answer = ""
    private var isLeftOpen = false

    // Where each request is sent on to, before the answer; and the addresses asked for.
    private val moves = ConcurrentLinkedQueue<String>()
    private val asked = CopyOnWriteArrayList<String>()

    private val client = HttpClient(OkHttp) {
        engine { proxy = ProxyBuilder.http("http://127.0.0.1:${this@KtorPageFetcherTest.proxy.localPort}") }
        followRedirects = false
        install(HttpTimeout) { requestTimeoutMillis = TIMEOUT_MILLIS }
    }

    private val fetcher = KtorPageFetcher(client, JvmAppDispatchers())

    init {
        thread(isDaemon = true) {
            while (!proxy.isClosed) runCatching { answerNext() }
        }
    }

    @AfterTest
    fun close() {
        client.close()
        proxy.close()
    }

    @Test
    fun `a page whose connection ends before the page does is offline, not a shorter page`() {
        val fetched = listOf(
            "Content-Length: 500\r\n\r\n$PAGE",
            "Transfer-Encoding: chunked\r\n\r\n${PAGE.length.toString(HEX)}\r\n$PAGE\r\n",
            "Content-Length: ${PAGE.length}\r\n\r\n$PAGE"
        ).map { outcomeOf("Content-Type: text/html\r\n$it") }

        assertEquals(listOf<Any?>(PageProblem.OFFLINE, PageProblem.OFFLINE, PAGE), fetched)
    }

    @Test
    fun `a page that stops arriving is too slow`() {
        isLeftOpen = true

        assertEquals(PageProblem.TOO_SLOW, outcomeOf("Content-Type: text/html\r\nContent-Length: 500\r\n\r\n$PAGE"))
    }

    @Test
    fun `a file's address is no article, by the type it declares or by its bytes`() {
        val text = listOf("text/html; charset=utf-8", "text/markdown", "application/xhtml+xml", "application/json")
        val files = listOf("application/pdf", "image/png", "image/svg+xml", "application/zip")
        val bytes = "\u0000$PAGE"

        val declared = (text + files).map { outcomeOf("Content-Type: $it\r\n\r\n$PAGE") }

        val undeclared = listOf(
            "\r\n$PAGE",
            "Content-Type: application/octet-stream\r\n\r\n$PAGE",
            "Content-Type: binary/octet-stream\r\n\r\n$PAGE",
            "\r\n$bytes",
            "Content-Type: application/octet-stream\r\n\r\n$bytes",
            "Content-Type: text/html\r\n\r\n$bytes"
        ).map { outcomeOf(it) }

        assertEquals(
            text.map { PAGE } + files.map { PageProblem.NOT_ARTICLE },
            declared
        )

        assertEquals(
            List(3) { PAGE } + List(3) { PageProblem.NOT_ARTICLE },
            undeclared
        )
    }

    // java.net.URI took `?lang=en` for the folder's, not the page's.
    @Test
    fun `a redirect is followed as a browser does, from an address with a space or a pipe too`() {
        moves += listOf("?lang=en", "my page|2", "//93.184.216.34/end")

        val fetched = pageOf("http://93.184.216.34/dir/a page|1?q=a|b")

        assertEquals(PAGE, fetched)

        assertEquals(
            listOf("/dir/a%20page%7C1?q=a%7Cb", "/dir/a%20page%7C1?lang=en", "/dir/my%20page%7C2", "/end"),
            asked.map { it.removePrefix("http://93.184.216.34") }
        )
    }

    @Test
    fun `five redirects are followed and no more, and none to this computer or its network`() {
        val problems = listOf(
            List(5) { "/$it" },
            List(6) { "/$it" },
            listOf("/a", "http://127.0.0.1/admin"),
            listOf("//192.168.1.1/"),
            listOf("file:///etc/passwd")
        ).map {
            moves += it
            pageOf(URL).also { moves.clear() }
        }

        assertEquals(
            listOf<Any?>(
                PAGE,
                PageProblem.REFUSED,
                PageProblem.LOCAL_ADDRESS,
                PageProblem.LOCAL_ADDRESS,
                PageProblem.REFUSED
            ),
            problems
        )
    }

    private fun pageOf(url: String): Any? = outcomeOf("Content-Type: text/html\r\n\r\n$PAGE", url)

    // The page's text, or why there is none.
    private fun outcomeOf(headersAndBody: String, url: String = URL): Any? {
        answer = "HTTP/1.1 200 OK\r\nConnection: close\r\n$headersAndBody"

        return when (val fetched = runBlocking { fetcher.fetch(url) }) {
            is Outcome.Success -> fetched.value.html
            is Outcome.Failure -> fetched.error
        }
    }

    private fun answerNext() {
        val connection = proxy.accept()
        val request = connection.getInputStream().bufferedReader()
        val lines = generateSequence { request.readLine() }.takeWhile { it.isNotEmpty() }.toList()
        asked += lines.first().split(" ")[1]

        val next = moves.poll()?.let { "HTTP/1.1 302 Found\r\nConnection: close\r\nLocation: $it\r\n\r\n" }

        connection.getOutputStream().run {
            write((next ?: answer).toByteArray(Charsets.ISO_8859_1))
            flush()
        }

        if (!isLeftOpen) connection.close()
    }

    private companion object {
        const val HEX = 16
        const val PAGE = "<p>A page</p>"
        const val TIMEOUT_MILLIS = 2_000L
        const val URL = "http://93.184.216.34/page"
    }
}
