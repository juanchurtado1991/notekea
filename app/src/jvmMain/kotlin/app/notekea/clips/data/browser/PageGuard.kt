package app.notekea.clips.data.browser

import app.notekea.clips.data.LocalRefusingDns
import app.notekea.core.web.domain.PageProblem
import okhttp3.Dns
import java.io.BufferedInputStream
import java.io.IOException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.concurrent.ConcurrentHashMap

/**
 * The only way out of the browser that reads pages: a proxy on this computer that looks each host up with [dns],
 * which refuses the local network, and connects to the very address it looked up. So a redirect, a script or a name
 * that changes its address reaches nothing local. It serves only who knows its [password], made for each browser.
 */
internal class PageGuard(
    private val dns: Dns = LocalRefusingDns(),
    private val connect: (InetSocketAddress) -> Socket = ::connected
) : AutoCloseable {
    private val server = ServerSocket(0, 0, InetAddress.getLoopbackAddress())
    private val open = ConcurrentHashMap.newKeySet<Socket>()
    private val problems = ConcurrentHashMap<String, PageProblem>()

    val password: String = Base64.getUrlEncoder().withoutPadding().encodeToString(
        ByteArray(PASSWORD_BYTES).also { SecureRandom().nextBytes(it) }
    )

    val address: String = "http://${server.inetAddress.hostAddress}:${server.localPort}"

    private val expected = "Basic ${Base64.getEncoder().encodeToString("$USER:$password".toByteArray())}"

    init {
        Thread.ofVirtual().start(::accept)
    }

    /** Why [host] was not reached the last time the browser asked for it; null when it was. */
    fun problemOf(host: String): PageProblem? = problems[host.removeSurrounding("[", "]").lowercase()]

    private fun accept() {
        while (!server.isClosed) {
            val client = try {
                server.accept()
            } catch (_: IOException) {
                return
            }

            Thread.ofVirtual().start { using(client) { serve(client) } }
        }
    }

    // A connection that breaks ends alone: the browser sees it close.
    private fun using(socket: Socket, use: () -> Unit) {
        open += socket

        try {
            if (!server.isClosed) use()
        } catch (_: IOException) {
            // Either side left.
        } finally {
            socket.close()
            open -= socket
        }
    }

    private fun serve(client: Socket) {
        val input = BufferedInputStream(client.getInputStream())
        val output = client.getOutputStream()
        val request = GuardRequest.read(input) ?: return

        val isKnown = MessageDigest.isEqual(
            request.password.orEmpty().toByteArray(),
            expected.toByteArray()
        )

        if (!isKnown) return output.write(ASKS_PASSWORD)
        if (request.host == GREETING_HOST) return output.write(GREETS)

        val site = siteOf(request) ?: return output.write(REFUSES)

        using(site) {
            if (request.isTunnel) output.write(TUNNELS) else site.getOutputStream().write(request.forSite())

            Thread.ofVirtual().start {
                // Ends with either side: the other direction says how the connection went.
                runCatching {
                    input.transferTo(site.getOutputStream())
                    site.shutdownOutput()
                }
            }

            site.getInputStream().transferTo(output)
        }
    }

    // Looked up once, and connected to what was looked up: a second look could answer another address.
    private fun siteOf(request: GuardRequest): Socket? {
        val host = request.host.lowercase()

        val problem = try {
            val site = dns.lookup(host).firstNotNullOfOrNull { reached(InetSocketAddress(it, request.port)) }

            if (site != null) {
                problems -= host
                return site
            }

            PageProblem.OFFLINE
        } catch (_: LocalRefusingDns.Refused) {
            PageProblem.LOCAL_ADDRESS
        } catch (_: UnknownHostException) {
            PageProblem.OFFLINE
        } catch (_: SocketTimeoutException) {
            PageProblem.TOO_SLOW
        }

        problems[host] = problem
        return null
    }

    // Null when this address does not take the connection, and the host's next one is tried.
    private fun reached(address: InetSocketAddress): Socket? = try {
        connect(address)
    } catch (exception: SocketTimeoutException) {
        throw exception
    } catch (_: IOException) {
        null
    }

    override fun close() {
        server.close()
        open.forEach { it.close() }
    }

    companion object {
        /** A name no site has, answered here: asking for it is how the browser learns the password. */
        const val GREETING_HOST = "guard.invalid"
        const val USER = "notekea"

        private const val PASSWORD_BYTES = 32
        private const val CONNECT_MILLIS = 10_000
        private const val LINE_END = "\r\n"
        private val TUNNELS = "HTTP/1.1 200 Connection Established$LINE_END$LINE_END".toByteArray()
        private val GREETS = answer("204 No Content")
        private val REFUSES = answer("403 Forbidden", NO_BODY)
        private val ASKS_PASSWORD = answer(
            "407 Proxy Authentication Required",
            NO_BODY,
            "Proxy-Authenticate: Basic realm=\"$USER\""
        )
        private const val NO_BODY = "Content-Length: 0"

        private fun answer(status: String, vararg headers: String): ByteArray =
            listOf("HTTP/1.1 $status", *headers, "Connection: close")
                .joinToString(LINE_END, postfix = LINE_END + LINE_END)
                .toByteArray()

        private fun connected(address: InetSocketAddress): Socket {
            val socket = Socket()

            try {
                socket.connect(address, CONNECT_MILLIS)
            } catch (exception: IOException) {
                socket.close()
                throw exception
            }

            return socket
        }
    }
}
