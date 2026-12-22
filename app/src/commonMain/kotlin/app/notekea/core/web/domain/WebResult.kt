package app.notekea.core.web.domain

/** One web search result; [snippet] is the provider's. */
data class WebResult(
    val title: String,
    val url: String,
    val snippet: String
) {
    /** The site the page is on: "fao.org". */
    val domain: String
        get() = WebHost.of(url)
}
