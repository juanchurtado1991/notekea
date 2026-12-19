package app.notekea.editor.presentation.markdown

/**
 * A change of a note's text that leaves no mark alone: what it deletes ([deleted]), and the text it writes
 * ([inserted]) at [insertAt], both in the offsets of the text before it, which takes the cursor [cursorAfter] there.
 */
data class MarkEdit(
    val insertAt: Int,
    val deleted: List<IntRange> = emptyList(),
    val inserted: String = "",
    val cursorAfter: Int = insertAt
)
