package app.notekea.feature.clips.data.browser

import kotlinx.coroutines.CompletableDeferred
import okio.Buffer
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.atomic.AtomicInteger

/** onEvent must never wait for a call; one thread writes, one reads, so callers never block on a stalled browser. */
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

    fun start() {
        // Not virtual threads: a Windows pipe would pin the threads that carry them.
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
                orders.write(MESSAGE_END.toInt())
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
            end()
        }
    }

    /** Also for a browser that ended: what it started may hold its replies open. */
    fun end() {
        isOver = true
        unsent += NO_MORE
        waiting.values.forEach { it.completeExceptionally(DevToolsFailure(GONE)) }
        onEnd()
    }

    private fun messages(onMessage: (DevToolsData) -> Unit) {
        val buffer = ByteArray(BUFFER_BYTES)
        val message = Buffer()

        while (true) {
            val size = replies.read(buffer)
            if (size < 0) return
            var start = 0

            for (end in 0 until size) {
                if (buffer[end] != MESSAGE_END) continue
                message.write(buffer, start, end - start)
                onMessage(DevToolsData.of(message.readByteArray()))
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

    suspend fun call(method: String, vararg parameters: Pair<String, Any>, session: String? = null): DevToolsData {
        val id = lastId.incrementAndGet()
        val reply = CompletableDeferred<DevToolsData>().also { waiting[id] = it }

        try {
            send(id, method, parameters.toMap(), session)
            if (isOver) throw DevToolsFailure(GONE)
            return reply.await()
        } finally {
            waiting -= id
        }
    }

    fun tell(method: String, vararg parameters: Pair<String, Any>, session: String? = null) =
        send(lastId.incrementAndGet(), method, parameters.toMap(), session)

    private fun send(id: Int, method: String, parameters: Map<String, Any>, session: String?) {
        val message = mapOf(ID to id, METHOD to method, PARAMETERS to parameters) +
            session?.let { mapOf(SESSION to it) }.orEmpty()

        unsent += DevToolsData.written(message).toByteArray()
    }

    companion object {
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
