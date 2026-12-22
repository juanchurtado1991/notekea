package app.notekea.editor.presentation.markdown

/**
 * A change of a note's text that leaves no mark alone: [deleted] and [inserted] at [insertAt], in the offsets of the
 * text before it, with the cursor going to [cursorAfter].
 */
data class MarkEdit(
    val insertAt: Int,
    val deleted: List<IntRange> = emptyList(),
    val inserted: String = "",
    val cursorAfter: Int = insertAt
)
