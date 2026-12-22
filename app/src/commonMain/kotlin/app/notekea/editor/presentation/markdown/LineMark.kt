package app.notekea.editor.presentation.markdown

/**
 * The marks that open a line, from [start] to [end] (exclusive): a heading's, or a quote's `>` up to [quoteEnd]
 * followed by a list item's or a [callout]'s type (`[!tip]`).
 */
data class LineMark(
    val start: Int,
    val quoteEnd: Int,
    val end: Int,
    val isHeading: Boolean = false,
    val callout: String? = null
) {
    fun movedBy(offset: Int): LineMark = copy(
        start + offset,
        quoteEnd + offset,
        end + offset
    )
}
