package app.notekea.clips.data.browser

import app.notekea.clips.data.LocalRefusingDns
import app.notekea.core.web.domain.PageProblem
import okhttp3.Dns
import java.net.ConnectException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.SocketTimeoutException
import java.net.URI
import java.util.Base64
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The proxy the browser goes out by, spoken to over real sockets with a real site behind it. */
class PageGuardTest {
    private val site = StandInSite(mapOf("/page" to StandInSite.Page("the page")))
    private val looked = CopyOnWriteArrayList<String>()
    private val connected = CopyOnWriteArrayList<InetSocketAddress>()

    // What the site's name resolves to, one answer a look; any other name is looked up as the system does.
    private var answers = mutableListOf(PUBLIC)

    // The addresses whose connection is refused, or is not answered.
    private val refusing = mutableSetOf<String>()
    private val silent = mutableSetOf<String>()

    private val names = object : Dns {
        override fun lookup(hostname: String): List<InetAddress> {
            looked += hostname
            if (hostname != SITE) return Dns.SYSTEM.lookup(hostname)
            val answer = if (answers.size > 1) answers.removeFirst() else answers.first()
            return answer.split(' ').map { InetAddress.getByName(it) }
        }
    }

    // A public address answers as the site of these tests does, so nothing leaves the computer.
    private val guard = PageGuard(LocalRefusingDns(names)) {
        connected += it
        if (it.address.hostAddress in silent) throw SocketTimeoutException()
        if (it.address.hostAddress in refusing) throw ConnectException()
        Socket(InetAddress.getLoopbackAddress(), site.port)
    }

    @AfterTest
    fun tearDown() {
        guard.close()
        site.close()
    }

    @Test
    fun `a page is given to who knows the password, plain or through a tunnel`() {
        val plain = asked("GET http://$SITE/page HTTP/1.1")
        val tunnel = asked(
            "CONNECT $SITE:443 HTTP/1.1",
            then = "GET /page HTTP/1.1\r\nHost: $SITE\r\nConnection: close\r\n\r\n"
        )

        assertEquals(
            listOf(true, true, true),
            listOf(plain.endsWith("the page"), tunnel.startsWith("HTTP/1.1 200"), tunnel.endsWith("the page"))
        )

        assertEquals(
            listOf(PUBLIC to 80, PUBLIC to 443),
            connected.map { it.address.hostAddress to it.port }
        )
    }

    @Test
    fun `another program of the computer, without the password, is given nothing`() {
        val replies = listOf(null, "wrong").map { asked("GET http://$SITE/page HTTP/1.1", password = it) }

        assertEquals(
            listOf<Any>(listOf(true, true), emptyList<String>()),
            listOf(replies.map { it.startsWith("HTTP/1.1 407") }, looked.toList())
        )
    }

    @Test
    fun `an address of this computer or its network is refused in every spelling`() {
        val hosts = listOf("127.0.0.1", "localhost", "[::1]", "10.0.0.1", "192.168.1.1", "169.254.169.254", "0.0.0.0")

        val refused = hosts.map { host ->
            val reply = asked("CONNECT $host:80 HTTP/1.1")
            reply.startsWith("HTTP/1.1 403") to guard.problemOf(host)
        }

        assertEquals(
            listOf<Any>(hosts.map { true to PageProblem.LOCAL_ADDRESS }, emptyList<InetSocketAddress>()),
            listOf(refused, connected.toList())
        )
    }

    @Test
    fun `a name that turns local between two requests is refused at the second, never connected to`() {
        answers = mutableListOf(PUBLIC, "127.0.0.1")

        val replies = List(2) { asked("GET http://$SITE/page HTTP/1.1") }

        assertEquals<Any?>(
            listOf(listOf(true, false), PageProblem.LOCAL_ADDRESS, listOf(PUBLIC)),
            listOf(
                replies.map { it.endsWith("the page") },
                guard.problemOf(SITE),
                connected.map { it.address.hostAddress }
            )
        )
    }

    @Test
    fun `one request is one look, and the site is told nothing of the proxy`() {
        asked("GET http://$SITE/page HTTP/1.1")

        assertEquals<Any>(
            listOf(listOf(SITE), emptyList<String>()),
            listOf(looked.toList(), site.headers.single().filter { it.startsWith("proxy") })
        )
    }

    // The review of 2026-12-28: the first address that did not answer hid the site's others.
    @Test
    fun `a site is reached by any of its addresses, and is slow only when none answers`() {
        answers = mutableListOf("$PUBLIC $OTHER")
        silent += PUBLIC
        val reached = asked("GET http://$SITE/page HTTP/1.1").endsWith("the page")
        val problem = guard.problemOf(SITE)
        refusing += OTHER
        asked("GET http://$SITE/page HTTP/1.1")

        assertEquals<Any?>(listOf(true, null, PageProblem.TOO_SLOW), listOf(reached, problem, guard.problemOf(SITE)))
    }

    // The browser would send its next request down it, and the guard would pass it on as it came, password and all.
    @Test
    fun `a site that keeps its connection is said to close it`() {
        val head = asked("GET http://$SITE/page HTTP/1.1").lines()

        assertEquals(listOf(true, "Connection: close"), listOf(head[0].startsWith("HTTP/1.1 200"), head[1]))
    }

    @Test
    fun `closed with the browser, it takes no one in`() {
        guard.close()

        // One that comes as it closes may be let in by the system, and is given nothing.
        assertEquals("", runCatching { asked("GET http://$SITE/page HTTP/1.1") }.getOrDefault(""))
    }

    // The whole reply to a request that starts with [line]; [then] is what goes through a tunnel after it.
    private fun asked(line: String, password: String? = guard.password, then: String = ""): String {
        val address = URI(guard.address)

        return Socket(address.host, address.port).use { socket ->
            val known = password
                ?.let {
                    val pair = Base64.getEncoder().encodeToString("${PageGuard.USER}:$it".toByteArray())
                    "Proxy-Authorization: Basic $pair\r\n"
                }.orEmpty()

            socket.getOutputStream().write("$line\r\nHost: $SITE\r\n$known\r\n$then".toByteArray())
            String(socket.getInputStream().readAllBytes())
        }
    }

    private companion object {
        const val SITE = "site.test"
        const val PUBLIC = "93.184.216.34"
        const val OTHER = "93.184.216.35"
    }
}
