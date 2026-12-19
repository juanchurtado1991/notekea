package app.notekea.editor.presentation.markdown

/**
 * The marks that open a line of a note, from [start] to [end] (exclusive), where the line's text starts: a heading's,
 * or a quote's `>` up to [quoteEnd] and, after it, a list item's or a [callout]'s type (`[!tip]`).
 */
data class LineMark(
    val start: Int,
    val quoteEnd: Int,
    val end: Int,
    val isHeading: Boolean = false,
    val callout: String? = null
) {
    fun movedBy(offset: Int): LineMark = copy(
        start = start + offset,
        quoteEnd = quoteEnd + offset,
        end = end + offset
    )
}
