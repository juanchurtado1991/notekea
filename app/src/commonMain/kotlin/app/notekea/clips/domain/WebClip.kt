package app.notekea.clips.domain

data class WebClip(
    val url: String,
    val title: String,
    val notes: String,
    val article: Article,
    val videos: List<PageVideo> = emptyList(),
    val isWhole: Boolean = true
)
