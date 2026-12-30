package app.notekea.core.notes.domain.text

data class TextEdit(
    val start: Int,
    val end: Int,
    val replacement: String,
    val selectionStart: Int,
    val selectionEnd: Int
) {
    fun on(text: String): String = text.replaceRange(start, end, replacement)
}
