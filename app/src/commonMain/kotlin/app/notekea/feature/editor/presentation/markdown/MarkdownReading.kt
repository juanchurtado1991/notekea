package app.notekea.feature.editor.presentation.markdown

data class MarkdownReading(
    val spans: List<HighlightSpan>,
    val elements: List<MarkdownElement>,
    val lineMarks: List<LineMark>
)
