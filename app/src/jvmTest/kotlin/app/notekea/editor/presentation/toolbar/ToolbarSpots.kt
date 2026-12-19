package app.notekea.editor.presentation.toolbar

import androidx.compose.ui.geometry.Offset

/** What the toolbar tests click: a button by its label, a menu row by its text, or a spot of the window. */
internal sealed interface ToolbarSpot {
    data class Button(val label: String) : ToolbarSpot

    data class Row(val text: String) : ToolbarSpot

    data class At(val position: Offset) : ToolbarSpot
}

/** The toolbar's buttons and menu rows, and the spots of a 1200 × 900 px window at 1.5 density. */
internal object ToolbarSpots {
    val BOLD = ToolbarSpot.Button(label = "Bold")
    val CALLOUT = ToolbarSpot.Row(text = "Callout")
    val CHECKLIST = ToolbarSpot.Button(label = "Checklist")
    val FIND = ToolbarSpot.Button(label = "Find in note")
    val FOLDED = ToolbarSpot.Row(text = "Start folded")
    val HEADING = ToolbarSpot.Button(label = "Heading")
    val MEDIUM_HEADING = ToolbarSpot.Row(text = "Medium heading")
    val NOTE_LINK = ToolbarSpot.Button(label = "Link to a note")
    val TEMPLATE = ToolbarSpot.Button(label = "Insert template")
    val SOURCE = ToolbarSpot.Button(label = "Source: the note as written")
    val TAG = ToolbarSpot.Button(label = "Tag")
    val CODE_BLOCK = ToolbarSpot.Row(text = "Code block")
    val KOTLIN = ToolbarSpot.Row(text = "Kotlin")
    val MORE = ToolbarSpot.Button(label = "More")
    val TABLE_ROW = ToolbarSpot.Row(text = "Table")
    val TIP = ToolbarSpot.Row(text = "Tip")

    /** The cell of the table grid four columns across and three rows down, with More › Table open. */
    // The grid opens beside Table, which moves up as the More menu grows (Chart, Study card, Query).
    val FOUR_BY_THREE = ToolbarSpot.At(position = Offset(x = 460f, y = 752f))

    /** Bold where the toolbar is when the note is not scrolled. */
    val BOLD_SPOT = Offset(x = 625f, y = 78f)
    val TOOLBAR_GAP = ToolbarSpot.At(position = Offset(x = 400f, y = 78f))
    val THIRD_STEP = Offset(x = 137f, y = 394f)
    val TEXT = Offset(x = 300f, y = 318f)
}
