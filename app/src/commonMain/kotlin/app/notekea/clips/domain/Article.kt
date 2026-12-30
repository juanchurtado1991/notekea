package app.notekea.clips.domain

data class Article(val title: String, val paragraphs: List<String>) {
    val text: String get() = paragraphs.joinToString("\n\n")
}
