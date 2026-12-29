package app.notekea.clips.data.browser

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import java.net.InetAddress
import java.net.InetSocketAddress
import java.nio.charset.Charset
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors
import java.util.zip.GZIPOutputStream

/** A real site on this computer: [pages] by their path, any other a 404. Every path asked is in [asked]. */
class StandInSite(private val pages: Map<String, Page>) : AutoCloseable {
    val asked = CopyOnWriteArrayList<String>()

    /** The names of the headers of each request, in lower case. */
    val headers = CopyOnWriteArrayList<Set<String>>()

    private val threads = Executors.newVirtualThreadPerTaskExecutor()
    private val server = HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0).apply {
        executor = threads
        createContext("/") { exchange -> exchange.use { answer(it) } }
        start()
    }

    val port: Int get() = server.address.port

    private fun answer(exchange: HttpExchange) {
        val path = exchange.requestURI.path
        asked += path
        headers += exchange.requestHeaders.keys
            .map { it.lowercase() }
            .toSet()

        val page = pages[path] ?: Page("nothing here", status = 404)
        Thread.sleep(page.waitMillis)
        page.type?.let { exchange.responseHeaders.add("Content-Type", it) }
        page.location?.let { exchange.responseHeaders.add("Location", it) }

        page.headers.forEach { (name, value) -> exchange.responseHeaders.add(name, value) }
        if (page.isEndless) return endlessly(page, exchange)

        val body = page.body.toByteArray(page.charset)
        val said = body.size + page.missingBytes
        exchange.sendResponseHeaders(page.status, if (said == 0L) -1 else said)
        exchange.responseBody.write(body)
    }

    // With no length said, until whoever reads it leaves.
    private fun endlessly(page: Page, exchange: HttpExchange) {
        val isPacked = page.headers["Content-Encoding"] == "gzip"
        exchange.sendResponseHeaders(page.status, 0)
        val body = exchange.responseBody.let { if (isPacked) GZIPOutputStream(it) else it }
        val part = page.body.repeat(PART_BYTES).toByteArray(page.charset)
        while (true) body.write(part)
    }

    override fun close() {
        server.stop(0)
        threads.shutdownNow()
    }

    class Page(
        val body: String,
        val type: String? = "text/html; charset=utf-8",
        val status: Int = 200,
        val location: String? = null,
        val waitMillis: Long = 0,
        // How many more bytes it says it has than it sends, as a connection that is cut does.
        val missingBytes: Long = 0,
        val charset: Charset = Charsets.UTF_8,
        val headers: Map<String, String> = emptyMap(),
        // Its body is sent again and again.
        val isEndless: Boolean = false
    )

    private companion object {
        const val PART_BYTES = 1 shl 16
    }
}
