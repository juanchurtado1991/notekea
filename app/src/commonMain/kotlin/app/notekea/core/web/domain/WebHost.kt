package app.notekea.core.web.domain

/**
 * The site a web address is on, lower case without `www.` ("fao.org"); `https://fao.org?lang=en` and `https://FAO.org/`
 * are the same site.
 */
object WebHost {
    private val ENDS = setOf('/', '?', '#', '\\')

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
}
