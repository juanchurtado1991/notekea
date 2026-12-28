package app.notekea.clips.data.browser

import app.notekea.clips.data.PageBody
import app.notekea.clips.domain.FetchedPage
import app.notekea.core.domain.Outcome
import app.notekea.core.platform.domain.LinkAddress
import app.notekea.core.web.domain.PageProblem
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.charset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.util.Base64
import kotlin.time.Duration.Companion.seconds

/**
 * One page read in a tab of its own ([frame], spoken to by [session]): its document's answer is judged before the
 * browser takes it, a file's text is given as it came, and a page is given as its scripts left it once it loaded and
 * its network was almost idle, or at [LIMIT] with what it shows by then. [events] are the tab's.
 */
internal class PageLoad(
    private val devTools: DevTools,
    private val guard: PageGuard,
    private val session: String,
    private val frame: String,
    private val events: Channel<DevToolsEvent>
) {
    private var document = ""
    private var address = ""
    private val reached = mutableSetOf<String>()

    suspend fun CoroutineScope.read(url: HttpUrl): Outcome<FetchedPage, PageProblem> {
        devTools.call("Page.enable", session = session)
        devTools.call("Page.setLifecycleEventsEnabled", "enabled" to true, session = session)
        // The first address a tab asks for gives it the guard's password, with nothing of the page yet.
        devTools.call(NAVIGATE, "url" to "http://${PageGuard.GREETING_HOST}/", session = session)

        // Its reply comes once the document is shown, so it is not waited for.
        launch {
            val reply = devTools.call(NAVIGATE, "url" to url.toString(), session = session)
            if (reply.has(REFUSAL)) events.trySend(DevToolsEvent(REFUSAL, reply, session))
        }

        val ended = withTimeoutOrNull(LIMIT) { outcome() }

        return when {
            ended != null -> ended
            document.isEmpty() -> Outcome.Failure(PageProblem.TOO_SLOW)
            else -> shown()
        }
    }

    private suspend fun outcome(): Outcome<FetchedPage, PageProblem> {
        for (event in events) {
            when (event.name) {
                DOCUMENT_ANSWERED -> judged(event.data)?.let { return it }
                "Page.frameNavigated" -> moved(event.data.data("frame"))
                "Page.lifecycleEvent" -> if (isLoaded(event.data)) return shown()
                REFUSAL -> if (document.isEmpty()) return Outcome.Failure(problemOf(address) ?: PageProblem.OFFLINE)
            }
        }

        return Outcome.Failure(PageProblem.BROWSER_FAILED)
    }

    // A new document starts its own loading.
    private fun moved(to: DevToolsData) {
        if (to.text("id") != frame || to.text("url") == BLANK) return
        document = to.text(LOADER).orEmpty()
        address = to.text("url").orEmpty()
        reached.clear()
    }

    private fun isLoaded(event: DevToolsData): Boolean {
        val isOwn = event.text(FRAME) == frame && event.text(LOADER) == document
        if (isOwn) event.text("name")?.let(reached::add)
        return isOwn && reached.containsAll(LOADED)
    }

    // What the site answered for the page's document, before the browser takes it: null to go on with it.
    private suspend fun judged(answer: DevToolsData): Outcome<FetchedPage, PageProblem>? {
        val request = requireNotNull(answer.text(REQUEST))
        val asked = answer.data("request").text("url").orEmpty()
        val status = answer.number(STATUS)
        val isRedirect = status in REDIRECTS && header(answer, HttpHeaders.Location) != null
        address = asked

        val problem = when {
            // One the page went on to by itself, once shown: it is the browser's to refuse.
            document.isNotEmpty() -> null

            status == null -> problemOf(asked) ?: PageProblem.OFFLINE

            isRedirect -> PageProblem.REFUSED.takeUnless { leadsToPage(answer, asked) }

            status !in OK -> problemOf(asked) ?: PageProblem.REFUSED

            else -> return taken(answer, request, asked)
        }

        if (problem != null) return Outcome.Failure(problem)
        devTools.tell(GO_ON, REQUEST to request)
        return null
    }

    // A file's text as it came, and a page's left to the browser once it is known to be whole and a page.
    private suspend fun taken(
        answer: DevToolsData,
        request: String,
        asked: String
    ): Outcome<FetchedPage, PageProblem>? {
        val type = header(answer, HttpHeaders.ContentType)?.let { runCatching { ContentType.parse(it) }.getOrNull() }
        val kind = type?.withoutParameters()?.takeUnless { it in UNTYPED }
        val length = header(answer, HttpHeaders.ContentLength)?.toLongOrNull() ?: 0

        if (kind != null && !isText(kind)) return Outcome.Failure(PageProblem.NOT_ARTICLE)
        if (length > MAX_BYTES) return Outcome.Failure(PageProblem.TOO_LARGE)

        val body = try {
            devTools.call("Fetch.getResponseBody", REQUEST to request)
        } catch (_: DevToolsFailure) {
            // Its connection ended before it did.
            return Outcome.Failure(PageProblem.OFFLINE)
        }

        val content = body.text("body").orEmpty()
        val bytes = if (body.isTrue("base64Encoded")) Base64.getDecoder().decode(content) else content.toByteArray()
        val text = PageBody.textOf(bytes, type?.charset())

        // A browser may give what came of an answer cut short as if it were whole.
        val isCut = header(answer, HttpHeaders.ContentEncoding) == null && bytes.size < length

        return when {
            isCut -> {
                Outcome.Failure(PageProblem.OFFLINE)
            }

            bytes.size > MAX_BYTES -> {
                Outcome.Failure(PageProblem.TOO_LARGE)
            }

            // Its bytes tell a file sent as text, whatever type it was given.
            NUL in text -> {
                Outcome.Failure(PageProblem.NOT_ARTICLE)
            }

            kind in DRAWN -> {
                devTools.tell(GO_ON, REQUEST to request)
                null
            }

            else -> {
                Outcome.Success(FetchedPage(asked, text))
            }
        }
    }

    private suspend fun shown(): Outcome<FetchedPage, PageProblem> {
        val reply = withTimeoutOrNull(READ_LIMIT) {
            devTools.call("Runtime.evaluate", "expression" to READ_PAGE, "returnByValue" to true, session = session)
        } ?: return Outcome.Failure(PageProblem.TOO_SLOW)

        val html = reply.data("result").text("value") ?: return Outcome.Failure(PageProblem.TOO_LARGE)
        return Outcome.Success(FetchedPage(address, html))
    }

    private fun problemOf(url: String): PageProblem? = url.toHttpUrlOrNull()?.let { guard.problemOf(it.host) }

    private fun leadsToPage(answer: DevToolsData, from: String): Boolean {
        val to = LinkAddress.encoded(header(answer, HttpHeaders.Location).orEmpty())
        return from.toHttpUrlOrNull()?.resolve(to) != null
    }

    private fun header(answer: DevToolsData, name: String): String? = answer
        .list("responseHeaders")
        .firstOrNull { it.text("name").equals(name, ignoreCase = true) }
        ?.text("value")

    private fun isText(type: ContentType): Boolean {
        val format = type.contentSubtype.substringAfterLast(FORMAT_MARK).lowercase()
        val isApplication = type.contentType.equals(ContentType.Application.TYPE, true)
        return type.match(ContentType.Text.Any) || (isApplication && format in TEXT_FORMATS)
    }

    companion object {
        /** What [events] call the answer of the tab's own document, held until it is told to go on. */
        const val DOCUMENT_ANSWERED = "Fetch.requestPaused"
        const val STATUS = "responseStatusCode"
        const val REQUEST = "requestId"
        const val FRAME = "frameId"
        const val GO_ON = "Fetch.continueRequest"

        private const val NAVIGATE = "Page.navigate"
        private const val REFUSAL = "errorText"
        private const val LOADER = "loaderId"
        private const val BLANK = "about:blank"
        private val LOADED = setOf("load", "networkAlmostIdle")

        private val LIMIT = 20.seconds
        private val READ_LIMIT = 5.seconds
        private val OK = 200..299
        private val REDIRECTS = 300..399

        // A news page weighs 4 MB with its scripts (CNN's).
        private const val MAX_BYTES = 10 * 1024 * 1024
        private const val READ_PAGE =
            "(page => page.length > $MAX_BYTES ? null : page)(document.documentElement?.outerHTML ?? '')"

        private const val NUL = '\u0000'

        // `application/xhtml+xml` is XML, `application/ld+json` JSON.
        private const val FORMAT_MARK = '+'
        private val TEXT_FORMATS = setOf("xml", "json")
        private val DRAWN = setOf(ContentType.Text.Html, ContentType("application", "xhtml+xml"))
        private val UNTYPED = setOf(ContentType.Application.OctetStream, ContentType("binary", "octet-stream"))
    }
}
