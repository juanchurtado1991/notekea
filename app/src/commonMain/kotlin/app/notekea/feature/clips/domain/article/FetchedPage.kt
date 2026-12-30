package app.notekea.feature.clips.domain.article

data class FetchedPage(
    val url: String,
    val html: String,
    val isWhole: Boolean = true
)
