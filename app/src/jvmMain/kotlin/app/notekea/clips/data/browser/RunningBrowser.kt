package app.notekea.clips.data.browser

import app.notekea.clips.domain.FetchedPage
import app.notekea.core.domain.Outcome
import app.notekea.core.web.domain.PageProblem
import io.ktor.client.HttpClient
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.HttpUrl
import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Duration.Companion.seconds

/**
 * A browser that is running, each page read in a context that shares nothing with the others. It asks for no image,
 * video, sound or font of any page or frame, takes no download, and reaches the network by its [guard] alone.
 */
internal class RunningBrowser private constructor(
    private val process: BrowserProcess,
    private val guard: PageGuard
) {
    private lateinit var devTools: DevTools

    // The events of each page being read, by its session and by its frame.
    private val pages = ConcurrentHashMap<String, Channel<DevToolsEvent>>()

    /** Whether it ended, on its own or closed: it reads no other page. */
    val isOver: Boolean get() = devTools.isOver

    suspend fun read(url: HttpUrl): Outcome<FetchedPage, PageProblem> = try {
        // Its own limit is shorter: this one is for a browser that answers nothing at all.
        withTimeoutOrNull(SILENCE_LIMIT) { inContext(url) } ?: Outcome.Failure(PageProblem.TOO_SLOW)
    } catch (_: DevToolsFailure) {
        Outcome.Failure(PageProblem.BROWSER_FAILED)
    }

    private suspend fun inContext(url: HttpUrl): Outcome<FetchedPage, PageProblem> {
        val context = requireNotNull(
            devTools.call("Target.createBrowserContext", "disposeOnDetach" to true).text(CONTEXT)
        )

        val events = Channel<DevToolsEvent>(Channel.UNLIMITED)

        try {
            val tab = devTools.call("Target.createTarget", "url" to "about:blank", CONTEXT to context).text(TARGET)
            // A tab's own frame has its name.
            val frame = requireNotNull(tab)
            val attached = devTools.call("Target.attachToTarget", TARGET to frame, "flatten" to true)
            val session = requireNotNull(attached.text("sessionId"))
            pages[frame] = events
            pages[session] = events

            return coroutineScope {
                val load = PageLoad(devTools, guard, session, frame, events)
                with(load) { read(url) }.also { coroutineContext.cancelChildren() }
            }
        } finally {
            pages.values.removeAll { it === events }

            withContext(NonCancellable) {
                devTools.tell("Target.disposeBrowserContext", CONTEXT to context)
            }
        }
    }

    private suspend fun onEvent(tools: DevTools, event: DevToolsEvent) {
        if (event.session != null) {
            pages[event.session]?.trySend(event)
            return
        }

        val request = PageLoad.REQUEST to event.data.text(PageLoad.REQUEST).orEmpty()

        when (event.name) {
            "Fetch.authRequired" -> tools.tell(
                "Fetch.continueWithAuth",
                request,
                "authChallengeResponse" to answer(event)
            )

            PageLoad.DOCUMENT_ANSWERED -> decide(tools, event, request)
        }
    }

    private suspend fun decide(tools: DevTools, event: DevToolsEvent, request: Pair<String, Any>) {
        val isDocument = event.data.text(KIND) == DOCUMENT
        val isGreeting = event.data
            .data("request")
            .text("url")
            .orEmpty()
            .startsWith(GREETING)
        val page = event.data.text(PageLoad.FRAME)?.let { pages[it] }

        when {
            !isDocument -> tools.tell("Fetch.failRequest", request, "errorReason" to "BlockedByClient")
            isGreeting || page == null -> tools.tell(PageLoad.GO_ON, request)
            else -> page.trySend(event)
        }
    }

    // Only the guard is told a password: a site that asks for one is not given any.
    private fun answer(event: DevToolsEvent): Map<String, String> {
        val isGuard = event.data.data("authChallenge").text("source") == "Proxy"
        if (!isGuard) return mapOf(RESPONSE to "CancelAuth")
        return mapOf(RESPONSE to "ProvideCredentials", "username" to PageGuard.USER, "password" to guard.password)
    }

    private fun onEnd() {
        pages.values.forEach { it.close() }
    }

    /** Ends the browser and everything it had: its pages, its profile and its way out. */
    suspend fun close() {
        try {
            if (!isOver) devTools.tell("Browser.close")
        } catch (_: DevToolsFailure) {
            // It left before it was asked.
        } finally {
            process.close()
            guard.close()
        }
    }

    companion object {
        private const val CONTEXT = "browserContextId"
        private const val TARGET = "targetId"
        private const val KIND = "resourceType"
        private const val DOCUMENT = "Document"
        private const val RESPONSE = "response"
        private const val GREETING = "http://${PageGuard.GREETING_HOST}/"
        private val SILENCE_LIMIT = 40.seconds

        // The tab's documents are held once answered, and never asked for: what a page only shows. The greeting is
        // held before it is sent, as the browser asks for a password only for what is.
        private val HELD = listOf(
            mapOf("urlPattern" to "$GREETING*"),
            mapOf(KIND to DOCUMENT, "requestStage" to "Response"),
            mapOf(KIND to "Image"),
            mapOf(KIND to "Media"),
            mapOf(KIND to "Font")
        )

        /** Speaks to the browser of [process], listening at [address], whose way out is [guard]. */
        suspend fun open(
            process: BrowserProcess,
            address: String,
            guard: PageGuard,
            client: HttpClient
        ): RunningBrowser {
            val browser = RunningBrowser(process, guard)
            browser.devTools = DevTools.open(client, address, browser::onEvent, browser::onEnd)
            browser.devTools.call("Fetch.enable", "handleAuthRequests" to true, "patterns" to HELD)
            browser.devTools.call("Browser.setDownloadBehavior", "behavior" to "deny")
            return browser
        }
    }
}
