package app.notekea.editor.presentation.markdown

data class HighlightSpan(
    val kind: HighlightKind,
    val start: Int,
    val end: Int
)
