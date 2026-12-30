package app.notekea.editor.presentation.markdown

data class MarkEdit(
    val insertAt: Int,
    val deleted: List<IntRange> = emptyList(),
    val inserted: String = "",
    val cursorAfter: Int = insertAt
)
