package app.notekea.clips.data.browser

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.websocket.DefaultClientWebSocketSession
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.client.plugins.websocket.webSocketSession
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import java.net.Proxy
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

/** The orders a browser takes and what it tells, by its DevTools protocol; [onEvent] is never to wait for a [call]. */
internal class DevTools private constructor(
    private val socket: DefaultClientWebSocketSession,
    private val onEvent: suspend (DevToolsEvent) -> Unit,
    private val onEnd: () -> Unit
) {
    private val lastId = AtomicInteger()
    private val waiting = ConcurrentHashMap<Int, CompletableDeferred<DevToolsData>>()

    @Volatile
    var isOver = false
        private set

    private suspend fun listen() {
        try {
            for (frame in socket.incoming) {
                if (frame is Frame.Text) read(DevToolsData.of(frame.readText()))
            }
        } finally {
            isOver = true
            waiting.values.forEach { it.completeExceptionally(DevToolsFailure(GONE)) }
            onEnd()
        }
    }

    private suspend fun read(message: DevToolsData) {
        val name = message.text(METHOD)

        if (name != null) {
            return onEvent(DevToolsEvent(name, message.data(PARAMETERS), message.text(SESSION)))
        }

        val reply = message.number(ID)?.let(waiting::remove) ?: return

        if (message.has(ERROR)) {
            reply.completeExceptionally(DevToolsFailure(message.data(ERROR).text("message").orEmpty()))
        } else {
            reply.complete(message.data("result"))
        }
    }

    /** Orders [method] and waits for what it gives; throws [DevToolsFailure] when the browser cannot or is gone. */
    suspend fun call(method: String, vararg parameters: Pair<String, Any>, session: String? = null): DevToolsData {
        val id = lastId.incrementAndGet()
        val reply = CompletableDeferred<DevToolsData>().also { waiting[id] = it }

        try {
            send(id, method, parameters.toMap(), session)
            // One that ended meanwhile answers no more.
            if (isOver) throw DevToolsFailure(GONE)
            return reply.await()
        } finally {
            waiting -= id
        }
    }

    /** Orders [method] and goes on: its reply is not waited for. */
    suspend fun tell(method: String, vararg parameters: Pair<String, Any>) {
        send(lastId.incrementAndGet(), method, parameters.toMap(), null)
    }

    private suspend fun send(id: Int, method: String, parameters: Map<String, Any>, session: String?) {
        val message = mapOf(ID to id, METHOD to method, PARAMETERS to parameters) +
            session?.let { mapOf(SESSION to it) }.orEmpty()

        try {
            socket.send(Frame.Text(DevToolsData.written(message)))
        } catch (_: Exception) {
            // A socket that closed fails as a cancelled one does: only the page's own cancellation is one.
            currentCoroutineContext().ensureActive()
            throw DevToolsFailure(GONE)
        }
    }

    companion object {
        private const val ID = "id"
        private const val METHOD = "method"
        private const val PARAMETERS = "params"
        private const val SESSION = "sessionId"
        private const val ERROR = "error"
        private const val GONE = "The browser is gone"

        /** The client browsers are spoken to with: straight to this computer, whatever proxy the system has. */
        fun client(): HttpClient = HttpClient(OkHttp) {
            engine { config { proxy(Proxy.NO_PROXY) } }
            install(WebSockets)
        }

        /** Speaks to the browser that listens at [address]. */
        suspend fun open(
            client: HttpClient,
            address: String,
            onEvent: suspend (DevTools, DevToolsEvent) -> Unit,
            onEnd: () -> Unit
        ): DevTools {
            val socket = client.webSocketSession(address)
            lateinit var tools: DevTools
            tools = DevTools(socket, { onEvent(tools, it) }, onEnd)
            socket.launch { tools.listen() }
            return tools
        }
    }
}
