package app.notekea.clips.data.browser

import kotlinx.coroutines.CompletableDeferred
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.atomic.AtomicInteger

/**
 * The [orders] a browser takes and its [replies], by its DevTools protocol: JSON messages, each ended by a zero.
 * [onEvent] is told what it says on its own, and is never to wait for a [call]; [onEnd], that it is gone. Whoever orders
 * never waits for a browser that stopped reading: one thread alone writes, and one alone reads and closes [replies].
 */
internal class DevTools(
    private val orders: OutputStream,
    private val replies: InputStream,
    private val onEvent: (DevToolsEvent) -> Unit,
    private val onEnd: () -> Unit
) {
    private val lastId = AtomicInteger()
    private val waiting = ConcurrentHashMap<Int, CompletableDeferred<DevToolsData>>()
    private val unsent = LinkedBlockingQueue<ByteArray>()

    @Volatile
    var isOver = false
        private set

    /** Listens to the browser from now on, until it ends. */
    fun start() {
        // Not virtual threads: a Windows pipe would hold the ones that carry them.
        val threads = Thread.ofPlatform().daemon().name(THREAD)
        threads.start(::listen)
        threads.start(::write)
    }

    private fun write() {
        try {
            while (true) {
                val message = unsent.take()
                if (message === NO_MORE) return
                orders.write(message)
                orders.flush()
            }
        } catch (_: IOException) {
            // It is gone or being closed: its replies end too, which is what tells it.
        }
    }

    private fun listen() {
        try {
            replies.use { messages(::read) }
        } catch (_: IOException) {
            // It ended in the middle of something.
        } finally {
            isOver = true
            unsent += NO_MORE
            waiting.values.forEach { it.completeExceptionally(DevToolsFailure(GONE)) }
            onEnd()
        }
    }

    private fun messages(onMessage: (DevToolsData) -> Unit) {
        val buffer = ByteArray(BUFFER_BYTES)
        var message = ByteArrayOutputStream()

        while (true) {
            val size = replies.read(buffer)
            if (size < 0) return
            var start = 0

            for (end in 0 until size) {
                if (buffer[end] != MESSAGE_END) continue
                message.write(buffer, start, end - start)
                onMessage(DevToolsData.of(message.toString(Charsets.UTF_8)))
                message = ByteArrayOutputStream()
                start = end + 1
            }

            message.write(buffer, start, size - start)
        }
    }

    private fun read(message: DevToolsData) {
        val name = message.text(METHOD)

        if (name != null) {
            return onEvent(DevToolsEvent(name, message.data(PARAMETERS), message.text(SESSION)))
        }

        val reply = message.number(ID)?.let(waiting::remove) ?: return

        if (message.has(ERROR)) {
            reply.completeExceptionally(DevToolsFailure(message.data(ERROR).text(REASON).orEmpty()))
        } else {
            reply.complete(message.data(RESULT))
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
    fun tell(method: String, vararg parameters: Pair<String, Any>, session: String? = null) =
        send(lastId.incrementAndGet(), method, parameters.toMap(), session)

    private fun send(id: Int, method: String, parameters: Map<String, Any>, session: String?) {
        val message = mapOf(ID to id, METHOD to method, PARAMETERS to parameters) +
            session?.let { mapOf(SESSION to it) }.orEmpty()

        synchronized(orders) {
            orders.write(DevToolsData.written(message).toByteArray() + MESSAGE_END)
            orders.flush()
        }
    }

    companion object {
        /** The name a page's session goes by, in what is said of it and to it. */
        const val SESSION = "sessionId"

        private const val ID = "id"
        private const val METHOD = "method"
        private const val PARAMETERS = "params"
        private const val RESULT = "result"
        private const val ERROR = "error"
        private const val REASON = "message"
        private const val GONE = "The browser is gone"
        private const val THREAD = "DevTools"
        private const val BUFFER_BYTES = 1 shl 16
        private const val MESSAGE_END: Byte = 0
        private val NO_MORE = ByteArray(0)
    }
}
