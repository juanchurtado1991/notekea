package app.notekea.feature.editor.presentation.toolbar

import app.notekea.core.common.markdown.CalloutKind
import app.notekea.feature.editor.domain.blocks.PieceContent
import app.notekea.feature.editor.domain.editing.FormatAction

data class FormatActions(
    val bold: FormatAction.Wrap,
    val italic: FormatAction.Wrap,
    val strikethrough: FormatAction.Wrap,
    val highlight: FormatAction.Wrap,
    val inlineCode: FormatAction.Wrap,
    val headings: List<FormatAction.Line>,
    val bulletList: FormatAction.Line,
    val numberedList: FormatAction.Line,
    val checklist: FormatAction.Line,
    val quote: FormatAction.Line,
    val tableColumnNames: List<String>,
    val tableCellText: String,
    val calloutPlaceholder: String,
    val calloutTitles: Map<CalloutKind, String>
) {
    fun table(columns: Int, rows: Int): FormatAction.Table = FormatAction.Table(
        tableColumnNames.take(columns),
        rows,
        tableCellText
    )

    fun callout(kind: CalloutKind, isFolded: Boolean): FormatAction.Callout = FormatAction.Callout(
        kind.name.lowercase(),
        calloutTitles.getValue(kind),
        calloutPlaceholder,
        isFolded
    )

    companion object {
        const val QUERY_TEXT = "sort:\n  property: title\n  order: ascending\ncolumns: [tags]"

        val NEW_WEB_LINK = PieceContent.Link("", "", false)

        const val TABLE_MAX_COLUMNS = 8
        const val TABLE_MAX_ROWS = 6
    }
}
