package app.notekea.feature.editor.presentation.markdown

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
