package app.notekea.feature.clips.domain.article

data class Article(val title: String, val paragraphs: List<String>) {
    val text: String get() = paragraphs.joinToString("\n\n")
}
