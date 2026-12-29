package app.notekea.clips.data.browser

import app.notekea.clips.data.PageBody
import app.notekea.clips.domain.FetchedPage
import app.notekea.core.domain.Outcome
import app.notekea.core.platform.domain.LinkAddress
import app.notekea.core.web.domain.PageProblem
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.charset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okio.Buffer
import java.util.Base64
import kotlin.time.Duration.Companion.seconds

/**
 * One page read in a tab of its own ([frame], spoken to by [session]): each answer for the tab's document, the first
 * and those its scripts lead to, is judged before the browser takes it; a file's text is given as it came, and a page
 * as its scripts left it once it loaded and its network was almost idle, or at [LIMIT] with what it shows by then.
 * [events] are the tab's.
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

    // Whether another document was asked for and is not judged yet: the one shown is only on the way to it.
    private var isLeaving = false

    private val isShown: Boolean get() =
        document.isNotEmpty() && !isLeaving && reached.containsAll(LOADED)

    suspend fun CoroutineScope.read(url: HttpUrl): Outcome<FetchedPage, PageProblem> {
        devTools.call(TELL_PAGE, session = session)
        devTools.call(TELL_LOADING, ENABLED to true, session = session)
        // The first address a tab asks for gives it the guard's password, with nothing of the page yet.
        devTools.call(NAVIGATE, ADDRESS to GREETING, session = session)

        // Its reply comes once the document is shown, so it is not waited for.
        launch {
            val reply = devTools.call(NAVIGATE, ADDRESS to url.toString(), session = session)
            if (reply.has(REFUSAL)) events.trySend(DevToolsEvent(REFUSAL, reply, session))
        }

        val ended = withTimeoutOrNull(LIMIT) { outcome() }

        return when {
            ended != null -> ended
            document.isEmpty() -> Outcome.Failure(PageProblem.TOO_SLOW)
            else -> shown(!isLeaving && LOADED_PAGE in reached)
        }
    }

    private suspend fun outcome(): Outcome<FetchedPage, PageProblem> {
        for (event in events) {
            val ended = when (event.name) {
                DOCUMENT_HELD -> judged(event.data)
                MOVED -> moved(event.data.data(TAB_FRAME))
                LOADING -> null.also { loaded(event.data) }
                REFUSAL -> Outcome.Failure(refusalOf(address) ?: PageProblem.OFFLINE).takeIf { document.isEmpty() }
                else -> null
            }

            if (ended != null) return ended
            if (isShown) return shown(true)
        }

        return Outcome.Failure(PageProblem.BROWSER_FAILED)
    }

    // A new document starts its own loading. The browser's own page for one that failed is not the page's.
    private fun moved(to: DevToolsData): Outcome<FetchedPage, PageProblem>? {
        if (to.text(ID) != frame || to.text(ADDRESS) == BLANK) return null
        to.text(FAILED_ADDRESS)?.let { return Outcome.Failure(refusalOf(it) ?: PageProblem.OFFLINE) }
        document = to.text(LOADER).orEmpty()
        address = to.text(ADDRESS).orEmpty()
        isLeaving = false
        reached.clear()
        return null
    }

    private fun loaded(event: DevToolsData) {
        val isOwn = event.text(FRAME) == frame && event.text(LOADER) == document
        if (isOwn) event.text(NAME)?.let(reached::add)
    }

    // What the site answered for a document of the tab, before the browser takes it: null to go on.
    private suspend fun judged(held: DevToolsData): Outcome<FetchedPage, PageProblem>? {
        val request = requireNotNull(held.text(REQUEST))
        val asked = held.data(ASKED).text(ADDRESS).orEmpty()
        val status = held.number(STATUS)
        if (document.isEmpty()) address = asked
        isLeaving = true

        val problem = when {
            // Only asked for: its answer is held in turn.
            status == null && !held.has(FAILED) -> {
                null
            }

            status == null -> {
                refusalOf(asked) ?: PageProblem.OFFLINE
            }

            status in REDIRECTS && header(held, HttpHeaders.Location) != null -> {
                PageProblem.REFUSED.takeUnless { leadsToPage(held, asked) }
            }

            status == HttpStatusCode.TooManyRequests.value -> {
                PageProblem.ASKS_LATER
            }

            status !in OK -> {
                refusalOf(asked) ?: PageProblem.REFUSED
            }

            else -> {
                return taken(held, request, asked)
            }
        }

        if (problem != null) return Outcome.Failure(problem)
        devTools.tell(GO_ON, REQUEST to request)
        return null
    }

    // A file's text as it came, and a page's given back to the browser once it is known to be whole and a page.
    private suspend fun taken(
        answer: DevToolsData,
        request: String,
        asked: String
    ): Outcome<FetchedPage, PageProblem>? {
        val type = header(answer, HttpHeaders.ContentType)?.let { runCatching { ContentType.parse(it) }.getOrNull() }
        val kind = type?.withoutParameters()?.takeUnless { it in UNTYPED }
        val length = header(answer, HttpHeaders.ContentLength)?.toLongOrNull() ?: 0
        val isToKeep = header(answer, HttpHeaders.ContentDisposition).orEmpty().startsWith(TO_KEEP, true)
        val isPage = kind in DRAWN && !isToKeep

        // A file the page starts to download: the page stays as it is, as in any browser. A text it leads to is shown.
        if (document.isNotEmpty() && (isToKeep || (type != null && !isText(type)))) {
            devTools.tell(REFUSE, REQUEST to request, WHY to GIVEN_UP)
            isLeaving = false
            return null
        }

        if (kind != null && !isText(kind)) return Outcome.Failure(PageProblem.NOT_ARTICLE)
        if (length > MAX_BYTES) return Outcome.Failure(PageProblem.TOO_LARGE)

        val bytes = try {
            bodyOf(request) ?: return Outcome.Failure(PageProblem.TOO_LARGE)
        } catch (_: DevToolsFailure) {
            // Its connection ended before it did.
            return Outcome.Failure(PageProblem.OFFLINE)
        }

        val text = PageBody.textOf(bytes, type?.charset())

        // A browser may give what came of an answer cut short as if it were whole.
        val isCut = header(answer, HttpHeaders.ContentEncoding) == null && bytes.size < length

        return when {
            isCut -> Outcome.Failure(PageProblem.OFFLINE)

            // Its bytes tell a file sent as text, whatever type it was given.
            NUL in text -> Outcome.Failure(PageProblem.NOT_ARTICLE)

            isPage -> null.also { giveBack(answer, request, bytes) }

            else -> Outcome.Success(FetchedPage(asked, text))
        }
    }

    // The body as the browser reads it, unpacked, stopped as soon as it is over [MAX_BYTES]: then null.
    private suspend fun bodyOf(request: String): ByteArray? {
        val body = BODY_HANDLE to requireNotNull(devTools.call(TAKE_BODY, REQUEST to request).text(BODY_STREAM))
        // Grows by parts, with no copy of what it has.
        val bytes = Buffer()

        try {
            do {
                val part = devTools.call(READ_BODY, body, PART_SIZE to PART_BYTES)
                val content = part.text(PART).orEmpty()
                val isEncoded = part.isTrue(IS_ENCODED)
                bytes.write(if (isEncoded) Base64.getDecoder().decode(content) else content.toByteArray())
                if (bytes.size > MAX_BYTES) return null
            } while (!part.isTrue(IS_LAST))
        } finally {
            devTools.tell(CLOSE_BODY, body)
        }

        return bytes.readByteArray()
    }

    // A body once taken is not the browser's any more: it is given the same answer, with it already unpacked.
    private fun giveBack(answer: DevToolsData, request: String, bytes: ByteArray) {
        val headers = answer
            .list(HEADERS)
            .filterNot { header -> PACKING.any { it.equals(header.text(NAME), true) } }
            .map { mapOf(NAME to it.text(NAME).orEmpty(), VALUE to it.text(VALUE).orEmpty()) }

        devTools.tell(
            GIVE_BACK,
            REQUEST to request,
            CODE to requireNotNull(answer.number(STATUS)),
            HEADERS to headers,
            BODY to Base64.getEncoder().encodeToString(bytes)
        )
    }

    private suspend fun shown(isWhole: Boolean): Outcome<FetchedPage, PageProblem> {
        val reply = withTimeoutOrNull(READ_LIMIT) {
            devTools.call(EVALUATE, EXPRESSION to READ_PAGE, AS_VALUE to true, session = session)
        } ?: return Outcome.Failure(PageProblem.TOO_SLOW)

        val html = reply.data(EVALUATED).text(VALUE) ?: return Outcome.Failure(PageProblem.TOO_LARGE)
        return Outcome.Success(FetchedPage(address, html, isWhole))
    }

    // Why the guard did not reach an address, if it was the guard.
    private fun refusalOf(address: String): PageProblem? = address.toHttpUrlOrNull()?.let { guard.problemOf(it.host) }

    private fun leadsToPage(answer: DevToolsData, from: String): Boolean {
        val to = LinkAddress.encoded(header(answer, HttpHeaders.Location).orEmpty())
        return from.toHttpUrlOrNull()?.resolve(to) != null
    }

    private fun header(answer: DevToolsData, name: String): String? = answer
        .list(HEADERS)
        .firstOrNull { it.text(NAME).equals(name, ignoreCase = true) }
        ?.text(VALUE)

    private fun isText(type: ContentType): Boolean {
        val format = type.contentSubtype.substringAfterLast(FORMAT_MARK).lowercase()
        val isApplication = type.contentType.equals(ContentType.Application.TYPE, true)
        return type.match(ContentType.Text.Any) || (isApplication && format in TEXT_FORMATS)
    }

    companion object {
        /** A document of a tab held, when it is asked for and once answered, until it is told what to do with it. */
        const val DOCUMENT_HELD = "Fetch.requestPaused"
        const val REQUEST = "requestId"
        const val ASKED = "request"
        const val FRAME = "frameId"
        const val ADDRESS = "url"
        const val GO_ON = "Fetch.continueRequest"
        const val REFUSE = "Fetch.failRequest"
        const val WHY = "errorReason"

        /** The page of a tab that has none. */
        const val BLANK = "about:blank"
        const val GREETING = "http://${PageGuard.GREETING_HOST}/"

        private const val TELL_PAGE = "Page.enable"
        private const val TELL_LOADING = "Page.setLifecycleEventsEnabled"
        private const val ENABLED = "enabled"
        private const val NAVIGATE = "Page.navigate"
        private const val REFUSAL = "errorText"
        private const val MOVED = "Page.frameNavigated"
        private const val LOADING = "Page.lifecycleEvent"
        private const val LOADED_PAGE = "load"
        private val LOADED = setOf(LOADED_PAGE, "networkAlmostIdle")

        private const val TAB_FRAME = "frame"
        private const val ID = "id"
        private const val LOADER = "loaderId"
        private const val FAILED_ADDRESS = "unreachableUrl"
        private const val FAILED = "responseErrorReason"
        private const val STATUS = "responseStatusCode"
        private const val HEADERS = "responseHeaders"
        private const val NAME = "name"
        private const val VALUE = "value"
        private const val GIVEN_UP = "Aborted"
        private const val TO_KEEP = "attachment"

        private const val TAKE_BODY = "Fetch.takeResponseBodyAsStream"
        private const val BODY_STREAM = "stream"
        private const val READ_BODY = "IO.read"
        private const val CLOSE_BODY = "IO.close"
        private const val BODY_HANDLE = "handle"
        private const val PART = "data"
        private const val PART_SIZE = "size"
        private const val IS_ENCODED = "base64Encoded"
        private const val IS_LAST = "eof"
        private const val GIVE_BACK = "Fetch.fulfillRequest"
        private const val CODE = "responseCode"
        private const val BODY = "body"
        private val PACKING = listOf(
            HttpHeaders.ContentEncoding,
            HttpHeaders.ContentLength,
            HttpHeaders.TransferEncoding
        )

        private const val EVALUATE = "Runtime.evaluate"
        private const val EXPRESSION = "expression"
        private const val AS_VALUE = "returnByValue"
        private const val EVALUATED = "result"

        private val LIMIT = 20.seconds
        private val READ_LIMIT = 5.seconds
        private val OK = 200..299
        private val REDIRECTS = 300..399

        // A news page weighs 4 MB with its scripts (CNN's).
        private const val MAX_BYTES = 10 * 1024 * 1024
        private const val PART_BYTES = 1024 * 1024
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
