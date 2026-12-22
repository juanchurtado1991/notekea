package app.notekea.editor.presentation.toolbar

import app.notekea.core.domain.markdown.CalloutKind
import app.notekea.editor.domain.FormatAction
import app.notekea.editor.domain.PieceContent

/**
 * The toolbar's [FormatAction]s with placeholders in the app's language, so the toolbar and the shortcuts insert the
 * same text.
 */
data class FormatActions(
    val bold: FormatAction.Bold,
    val italic: FormatAction.Italic,
    val strikethrough: FormatAction.Strikethrough,
    val highlight: FormatAction.Highlight,
    val inlineCode: FormatAction.InlineCode,
    val headings: List<FormatAction.Heading>,
    val bulletList: FormatAction.BulletList,
    val numberedList: FormatAction.NumberedList,
    val checklist: FormatAction.Checklist,
    val quote: FormatAction.Quote,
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
