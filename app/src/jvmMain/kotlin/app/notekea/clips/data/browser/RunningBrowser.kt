package app.notekea.clips.data.browser

import app.notekea.clips.domain.FetchedPage
import app.notekea.core.domain.Outcome
import app.notekea.core.web.domain.PageProblem
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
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
    private val devTools = DevTools(process.orders, process.replies, ::onEvent, ::onEnd)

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
        val created = devTools.call(CREATE_CONTEXT, GOES_WITH_NOTEKEA to true)
        val context = CONTEXT to requireNotNull(created.text(CONTEXT))
        val events = Channel<DevToolsEvent>(Channel.UNLIMITED)

        try {
            // Said of each context: without its name it is only of the one the browser starts with.
            devTools.call(TAKE_DOWNLOADS, BEHAVIOR to DENIED)
            val tab = devTools.call(CREATE_TAB, PageLoad.ADDRESS to PageLoad.BLANK, context).text(TARGET)
            // A tab's own frame has its name.
            val frame = requireNotNull(tab)
            val attached = devTools.call(ATTACH, TARGET to frame, ONE_CONNECTION to true)
            val session = requireNotNull(attached.text(DevTools.SESSION))
            pages[frame] = events
            pages[session] = events

            return coroutineScope {
                val load = PageLoad(devTools, guard, session, frame, events)
                with(load) { read(url) }.also { coroutineContext.cancelChildren() }
            }
        } finally {
            pages.values.removeAll { it === events }

            if (!isOver) devTools.tell(DISPOSE_CONTEXT, context)
        }
    }

    private fun onEvent(event: DevToolsEvent) {
        val request = PageLoad.REQUEST to event.data.text(PageLoad.REQUEST).orEmpty()

        when {
            // A page that asks the person something waits for the answer, and nobody sees it.
            event.name == DIALOG && event.session == null ->
                devTools.tell(ANSWER_DIALOG, ACCEPTED to false, session = event.session)

            event.session != null -> pages[event.session]?.trySend(event)

            event.name == ASKS_PASSWORD -> devTools.tell(GIVE_PASSWORD, request, CHALLENGE_ANSWER to answer(event))

            event.name == PageLoad.DOCUMENT_HELD -> decide(event, request)
        }
    }

    private fun decide(event: DevToolsEvent, request: Pair<String, Any>) {
        val isDocument = event.data.text(KIND) == DOCUMENT
        val address = event.data.data(PageLoad.ASKED).text(PageLoad.ADDRESS)
        val isGreeting = address.orEmpty().startsWith(PageLoad.GREETING)
        val page = event.data.text(PageLoad.FRAME)?.let { pages[it] }

        when {
            !isDocument -> devTools.tell(PageLoad.REFUSE, request, PageLoad.WHY to BLOCKED)
            isGreeting || page == null -> devTools.tell(PageLoad.GO_ON, request)
            else -> page.trySend(event)
        }
    }

    // Only the guard is told a password: a site that asks for one is not given any.
    private fun answer(event: DevToolsEvent): Map<String, String> {
        val isGuard = event.data.data(CHALLENGE).text(SOURCE) == PROXY
        if (!isGuard) return mapOf(RESPONSE to NO_PASSWORD)
        return mapOf(RESPONSE to PASSWORD_GIVEN, USER to PageGuard.USER, PASSWORD to guard.password)
    }

    private fun onEnd() {
        pages.values.forEach { it.close() }
    }

    /** Ends the browser and everything it had: its pages, its profile and its way out. */
    fun close() {
        process.close()
        guard.close()
    }

    companion object {
        private const val CREATE_CONTEXT = "Target.createBrowserContext"
        private const val DISPOSE_CONTEXT = "Target.disposeBrowserContext"
        private const val CREATE_TAB = "Target.createTarget"
        private const val ATTACH = "Target.attachToTarget"
        private const val TAKE_DOWNLOADS = "Browser.setDownloadBehavior"
        private const val HOLD = "Fetch.enable"
        private const val ASKS_PASSWORD = "Fetch.authRequired"
        private const val GIVE_PASSWORD = "Fetch.continueWithAuth"
        private const val DIALOG = "Page.javascriptDialogOpening"
        private const val ANSWER_DIALOG = "Page.handleJavaScriptDialog"

        private const val GOES_WITH_NOTEKEA = "disposeOnDetach"
        private const val ONE_CONNECTION = "flatten"
        private const val BEHAVIOR = "behavior"
        private const val DENIED = "deny"
        private const val ACCEPTED = "accept"
        private const val BLOCKED = "BlockedByClient"

        private const val WITH_PASSWORDS = "handleAuthRequests"
        private const val CHALLENGE = "authChallenge"
        private const val SOURCE = "source"
        private const val PROXY = "Proxy"
        private const val CHALLENGE_ANSWER = "authChallengeResponse"
        private const val NO_PASSWORD = "CancelAuth"
        private const val PASSWORD_GIVEN = "ProvideCredentials"
        private const val USER = "username"
        private const val PASSWORD = "password"

        private const val CONTEXT = "browserContextId"
        private const val TARGET = "targetId"
        private const val KIND = "resourceType"
        private const val DOCUMENT = "Document"
        private const val IMAGE = "Image"
        private const val MEDIA = "Media"
        private const val FONT = "Font"
        private const val PATTERNS = "patterns"
        private const val STAGE = "requestStage"
        private const val ANSWERED = "Response"
        private const val RESPONSE = "response"
        private val SILENCE_LIMIT = 40.seconds

        // A document is held when it is asked for, as a browser gives the guard its password only for what is, and once
        // answered; never asked for, what a page only shows.
        private val HELD = listOf(
            mapOf(KIND to DOCUMENT),
            mapOf(KIND to DOCUMENT, STAGE to ANSWERED),
            mapOf(KIND to IMAGE),
            mapOf(KIND to MEDIA),
            mapOf(KIND to FONT)
        )

        /** Speaks to the browser of [process], whose way out is [guard]. */
        suspend fun open(process: BrowserProcess, guard: PageGuard): RunningBrowser {
            val browser = RunningBrowser(process, guard)
            browser.devTools.start()
            browser.devTools.call(HOLD, WITH_PASSWORDS to true, PATTERNS to HELD)
            return browser
        }
    }
}
