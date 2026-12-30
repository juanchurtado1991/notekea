package app.notekea.core.web.domain

data class WebResult(
    val title: String,
    val url: String,
    val snippet: String
) {
    val domain: String
        get() = WebHost.of(url)
}
