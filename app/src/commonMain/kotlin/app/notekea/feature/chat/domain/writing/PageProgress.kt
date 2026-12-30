package app.notekea.feature.chat.domain.writing

data class PageProgress(
    val done: Int = 0,
    val total: Int = 0,
    val url: String = "",
    val found: Int? = null
)
