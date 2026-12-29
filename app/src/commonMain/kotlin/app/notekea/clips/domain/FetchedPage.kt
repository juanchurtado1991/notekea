package app.notekea.clips.domain

/**
 * A web page as downloaded: its [html] and the [url] it ended at, after any redirect. Not [isWhole] when the time ran
 * out before the browser said it had loaded: something of it may be missing.
 */
data class FetchedPage(
    val url: String,
    val html: String,
    val isWhole: Boolean = true
)
