package app.notekea.feature.chat.domain.tools.reading

data class OutlinePart(
    val heading: String,
    val level: Int,
    val start: Int,
    val end: Int
) {
    fun textIn(text: String): String = text.substring(start, end).trim()
}
