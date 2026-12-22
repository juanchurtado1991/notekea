package app.notekea.editor.presentation.markdown

/**
 * What [MarkdownHighlighter] reads in a text: the [spans] to style, the [elements] with their marks, and the marks that
 * open its lines.
 */
data class MarkdownReading(
    val spans: List<HighlightSpan>,
    val elements: List<MarkdownElement>,
    val lineMarks: List<LineMark>
)
