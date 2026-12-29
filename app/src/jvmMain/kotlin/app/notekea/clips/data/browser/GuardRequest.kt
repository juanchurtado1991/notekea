package app.notekea.clips.data.browser

import java.io.InputStream

/**
 * The start of a request the browser sends its proxy: a tunnel to [host] and [port], or a plain one whose address
 * goes in its first line. [password] is what it was given to use the proxy with.
 */
internal class GuardRequest private constructor(
    private val method: String,
    private val target: String,
    private val headers: List<String>
) {
    val isTunnel: Boolean get() = method == TUNNEL
    val password: String? get() = headers
        .firstOrNull { nameOf(it) == AUTHORIZATION }
        ?.substringAfter(':')
        ?.trim()

    val host: String get() = authority.take(portStart ?: authority.length).removeSurrounding("[", "]")
    val port: Int get() = portStart?.let { authority.drop(it + 1).toIntOrNull() } ?: HTTP_PORT

    private val address: String get() = target.substringAfter(SCHEME_END)
    private val authority: String get() = address.takeWhile { it !in AUTHORITY_ENDS }

    // An IPv6 address holds colons of its own: `[::1]:80`.
    private val portStart: Int? get() = authority.lastIndexOf(':').takeIf { it > authority.lastIndexOf(']') }

    /** The request as its site takes it: the path alone, nothing said to the proxy, one request a connection. */
    fun forSite(): ByteArray {
        val path = address.drop(authority.length)
        val rooted = if (path.startsWith(ROOT)) path else ROOT + path
        val kept = headers.filterNot { nameOf(it) in OWN_HEADERS }

        return (listOf("$method $rooted $VERSION") + kept + CLOSES)
            .joinToString(LINE_END, postfix = LINE_END + LINE_END)
            .toByteArray(Charsets.ISO_8859_1)
    }

    private fun nameOf(header: String): String = header.substringBefore(':').trim().lowercase()

    companion object {
        /** The request [input] starts with, or null when it ends before it does or is none. */
        fun read(input: InputStream): GuardRequest? {
            val head = StringBuilder()

            while (!head.endsWith(LINE_END + LINE_END)) {
                val byte = input.read()
                if (byte < 0 || head.length > MOST_BYTES) return null
                head.append(byte.toChar())
            }

            val lines = head.trimEnd().split(LINE_END)
            val first = lines.first().split(' ')
            if (first.size != FIRST_LINE_PARTS) return null

            return GuardRequest(first[0], first[1], lines.drop(1))
        }

        private const val TUNNEL = "CONNECT"
        private const val AUTHORIZATION = "proxy-authorization"
        private const val VERSION = "HTTP/1.1"
        private const val CLOSES = "Connection: close"
        private const val LINE_END = "\r\n"
        private const val SCHEME_END = "://"
        private const val ROOT = "/"
        private const val AUTHORITY_ENDS = "/?#"
        private const val HTTP_PORT = 80
        private const val FIRST_LINE_PARTS = 3

        // A site's cookies go in it: servers take 8 to 16 KB.
        private const val MOST_BYTES = 64 * 1024
        private val OWN_HEADERS = setOf(AUTHORIZATION, "proxy-connection", "connection")
    }
}
