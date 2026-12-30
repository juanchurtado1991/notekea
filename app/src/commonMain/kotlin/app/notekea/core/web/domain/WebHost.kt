package app.notekea.core.web.domain

import app.notekea.core.domain.markdown.WebAddress

object WebHost {
    private val ENDS = setOf('/', '?', '#', '\\')
    private val PORT = Regex("://[^/?]*(:\\d+)(?=[/?]|$)")

    /** Stops at `/?#\` and drops `user@`, else `evil.com?x=.fao.org` or `fao.org@evil.com` passes as fao.org. */
    fun of(address: String): String = address
        .substringAfter(delimiter = "://")
        .takeWhile {
            it !in ENDS
        }.substringAfterLast(delimiter = '@')
        .substringBefore(delimiter = ':')
        .lowercase()
        .removePrefix("www.")

    fun withPort(address: String): String {
        val port = PORT.find(WebAddress.withoutFragment(address))
        return of(address) + port?.groupValues?.get(1).orEmpty()
    }
}
