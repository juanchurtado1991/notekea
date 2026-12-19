package app.notekea.editor.presentation.toolbar

import app.notekea.core.domain.markdown.CalloutKind
import app.notekea.editor.domain.FormatAction
import app.notekea.editor.domain.PieceContent

/**
 * The toolbar's [FormatAction]s with their placeholders in the app's language, so the toolbar and the shortcuts insert
 * the same text. A callout is titled with its type in plain words ([calloutTitles]), as a note shows it; a table's
 * cells hold sample text ([tableCellText]) under numbered column names.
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
    /** A table of [columns] (up to [TABLE_MAX_COLUMNS]) and [rows] rows of sample text to type over. */
    fun table(columns: Int, rows: Int): FormatAction.Table = FormatAction.Table(
        columnNames = tableColumnNames.take(n = columns),
        rows = rows,
        cellText = tableCellText
    )

    fun callout(kind: CalloutKind, isFolded: Boolean): FormatAction.Callout = FormatAction.Callout(
        type = kind.name.lowercase(),
        title = calloutTitles.getValue(kind),
        placeholder = calloutPlaceholder,
        isFolded = isFolded
    )

    companion object {
        /** A query to start from: every note by its name, to be changed in its dialog. */
        const val QUERY_TEXT = "sort:\n  property: title\n  order: ascending\ncolumns: [tags]"

        /** The web link the toolbar's button opens in its dialog, to be written there. */
        val NEW_WEB_LINK = PieceContent.Link(text = "", address = "", isNote = false)

        /** The largest table the toolbar's size picker offers. */
        const val TABLE_MAX_COLUMNS = 8
        const val TABLE_MAX_ROWS = 6
    }
}
