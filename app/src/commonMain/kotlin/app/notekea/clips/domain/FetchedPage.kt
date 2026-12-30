package app.notekea.clips.domain

data class FetchedPage(
    val url: String,
    val html: String,
    val isWhole: Boolean = true
)
