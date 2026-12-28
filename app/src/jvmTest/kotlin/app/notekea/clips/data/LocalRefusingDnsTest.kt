package app.notekea.clips.data

import java.net.InetAddress
import java.net.SocketException
import java.net.UnknownHostException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/**
 * A page is never fetched from an address that is no public site: a provider's shared space, "this network", the
 * reserved top and an IPv4 address written inside an IPv6 one included.
 */
class LocalRefusingDnsTest {
    @Test
    fun `reserved ranges and private addresses inside IPv6 are local, a public address is not`() {
        val addresses = listOf(
            "100.64.0.1",
            "100.127.255.254",
            "0.1.2.3",
            "198.18.0.1",
            "240.0.0.1",
            "::ffff:10.0.0.1",
            "::ffff:127.0.0.1",
            "10.0.0.1",
            "100.63.0.1",
            "93.184.216.34",
            "::ffff:93.184.216.34",
            "2606:2800:220:1:248:1893:25c8:1946"
        )

        assertEquals(
            List(size = LOCAL) { true } + List(PUBLIC) { false },
            addresses.map { LocalRefusingDns.isLocal(InetAddress.getByName(it)) }
        )
    }

    // With IPv6 what a computer serves answers at a public address too: a page's script could reach it there.
    @Test
    fun `the computer's own public address is refused, and its neighbour's is not`() {
        val own = InetAddress.getByName("2001:db8:1::7")
        val dns = LocalRefusingDns({ listOf(InetAddress.getByName(it)) }, { it == own })

        assertFailsWith<LocalRefusingDns.Refused> { dns.lookup("2001:db8:1::7") }
        assertEquals(1, dns.lookup("2001:db8:1::8").size)
    }

    // It was thrown as it came, which nothing that reads a page expects.
    @Test
    fun `where the system does not say which addresses are its own, none is reached`() {
        val dns = LocalRefusingDns({ listOf(InetAddress.getByName("2001:db8:1::8")) }, { throw SocketException() })
        val refusal = assertFailsWith<UnknownHostException> { dns.lookup("example.com") }

        assertEquals(false, refusal is LocalRefusingDns.Refused)
    }

    private companion object {
        const val LOCAL = 8
        const val PUBLIC = 4
    }
}
