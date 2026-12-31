package app.notekea.feature.chat.domain.writing

internal data class WrittenBody(
    val text: String,
    val unbacked: List<String> = emptyList(),
    val isCut: Boolean = false
)
