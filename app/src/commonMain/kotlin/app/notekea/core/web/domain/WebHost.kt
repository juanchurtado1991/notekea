package app.notekea.core.web.domain

import app.notekea.core.domain.markdown.WebAddress

/**
 * The site a web address is on, lower case without `www.` ("fao.org"); `https://fao.org?lang=en` and `https://FAO.org/`
 * are the same site.
 */
object WebHost {
    private val ENDS = setOf('/', '?', '#', '\\')
    private val PORT = Regex("://[^/?]*(:\\d+)(?=[/?]|$)")

    /**
     * The host ends at the first `/`, `?`, `#` or `\`, and a `user@` before it is dropped; else
     * `https://evil.com?x=.fao.org` or `https://fao.org@evil.com` passes as fao.org.
     */
    fun of(address: String): String = address
        .substringAfter(delimiter = "://")
        .takeWhile {
            it !in ENDS
        }.substringAfterLast(delimiter = '@')
        .substringBefore(delimiter = ':')
        .lowercase()
        .removePrefix("www.")

    /** The site with the port [address] names, if any: "localhost:8080". */
    fun withPort(address: String): String {
        val port = PORT.find(WebAddress.withoutFragment(address))
        return of(address) + port?.groupValues?.get(1).orEmpty()
    }
}
