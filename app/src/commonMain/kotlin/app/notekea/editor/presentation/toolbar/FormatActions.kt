package app.notekea.editor.presentation.toolbar

import app.notekea.core.domain.markdown.CalloutKind
import app.notekea.editor.domain.FormatAction
import app.notekea.editor.domain.PieceContent

/**
 * The toolbar's [FormatAction]s with placeholders in the app's language, so the toolbar and the shortcuts insert the
 * same text.
 */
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
    /** A table of [columns] (at most [TABLE_MAX_COLUMNS]) and [rows] rows of sample text. */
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
        /** A query to start from: every note by its name. */
        const val QUERY_TEXT = "sort:\n  property: title\n  order: ascending\ncolumns: [tags]"

        /** An empty web link, written in its dialog. */
        val NEW_WEB_LINK = PieceContent.Link("", "", false)

        const val TABLE_MAX_COLUMNS = 8
        const val TABLE_MAX_ROWS = 6
    }
}
