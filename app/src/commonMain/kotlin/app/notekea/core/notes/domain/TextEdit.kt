package app.notekea.core.notes.domain

data class TextEdit(
    val start: Int,
    val end: Int,
    val replacement: String,
    val selectionStart: Int,
    val selectionEnd: Int
)
