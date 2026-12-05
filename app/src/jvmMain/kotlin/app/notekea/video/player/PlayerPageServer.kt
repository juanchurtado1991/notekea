package app.notekea.video.player

import java.net.InetAddress
import java.net.ServerSocket
import java.util.UUID
import kotlin.concurrent.thread

/**
 * A server on the loopback address for one player's page, so the page has an origin to tell YouTube. Only this
 * computer reaches it, and only at the path [serve] gives, which no other program can guess.
 */
internal class PlayerPageServer private constructor(
    private val socket: ServerSocket
) : AutoCloseable {
    @Volatile private var shown: String = ""
    private val path = "/" + UUID.randomUUID()

    val origin: String = "http://$HOST:${socket.localPort}"

    /** Serves [page] and gives the address that shows it. */
    fun serve(page: String): String {
        shown = page
        return origin + path
    }

    private fun accept() {
        while (!socket.isClosed) {
            val client = runCatching { socket.accept() }.getOrNull() ?: return

            client.use { connection ->
                val request = connection.getInputStream().bufferedReader().readLine().orEmpty()
                val isPage = request.split(' ').getOrNull(index = 1) == path
                val body = (if (isPage) shown else "").toByteArray()
                val status = if (isPage) "200 OK" else "404 Not Found"

                val head = "HTTP/1.1 $status\r\nContent-Type: text/html; charset=utf-8\r\n" +
                    "Content-Length: ${body.size}\r\nConnection: close\r\n\r\n"

                runCatching {
                    connection.getOutputStream().apply {
                        write(head.toByteArray())
                        write(body)
                        flush()
                    }
                }
            }
        }
    }

    override fun close() {
        runCatching { socket.close() }
    }

    companion object {
        private const val HOST = "127.0.0.1"
        private const val BACKLOG = 4

        /** Starts a server on a free port of the loopback address. */
        fun start(): PlayerPageServer {
            val socket = ServerSocket(0, BACKLOG, InetAddress.getByName(HOST))
            val server = PlayerPageServer(socket = socket)
            thread(isDaemon = true, name = "notekea-player-page") { server.accept() }
            return server
        }
    }
}
