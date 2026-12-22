package app.notekea.editor.presentation.markdown

/** The characters from [start] to [end] (exclusive) of a note's body are a [kind]. */
data class HighlightSpan(
    val kind: HighlightKind,
    val start: Int,
    val end: Int
)
