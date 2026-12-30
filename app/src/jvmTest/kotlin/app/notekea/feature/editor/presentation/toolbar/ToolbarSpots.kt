package app.notekea.feature.editor.presentation.toolbar

import androidx.compose.ui.geometry.Offset

internal sealed interface ToolbarSpot {
    data class Button(val label: String) : ToolbarSpot

    data class Row(val text: String) : ToolbarSpot

    data class At(val position: Offset) : ToolbarSpot
}

internal object ToolbarSpots {
    val BOLD = ToolbarSpot.Button("Bold")
    val CALLOUT = ToolbarSpot.Row("Callout")
    val CHECKLIST = ToolbarSpot.Button("Checklist")
    val FIND = ToolbarSpot.Button("Find in note")
    val FOLDED = ToolbarSpot.Row("Start folded")
    val HEADING = ToolbarSpot.Button("Heading")
    val MEDIUM_HEADING = ToolbarSpot.Row("Medium heading")
    val NOTE_LINK = ToolbarSpot.Button("Link to a note")
    val TEMPLATE = ToolbarSpot.Button("Insert template")
    val SOURCE = ToolbarSpot.Button("Source: the note as written")
    val TAG = ToolbarSpot.Button("Tag")
    val CODE_BLOCK = ToolbarSpot.Row("Code block")
    val KOTLIN = ToolbarSpot.Row("Kotlin")
    val MORE = ToolbarSpot.Button("More")
    val TABLE_ROW = ToolbarSpot.Row("Table")
    val TIP = ToolbarSpot.Row("Tip")

    // The grid opens beside Table, which moves up as the More menu grows.
    val FOUR_BY_THREE = ToolbarSpot.At(Offset(460f, 752f))

    val BOLD_SPOT = Offset(625f, 78f)
    val TOOLBAR_GAP = ToolbarSpot.At(Offset(400f, 78f))
    val THIRD_STEP = Offset(137f, 430f)
    val TEXT = Offset(300f, 354f)
}
