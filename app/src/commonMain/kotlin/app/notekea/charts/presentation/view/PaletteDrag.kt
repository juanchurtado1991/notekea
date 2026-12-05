package app.notekea.charts.presentation.view

import androidx.compose.ui.geometry.Offset

/** A shape dragged out of the palette, kept across frames: its button's place in the window, and the pointer's. */
internal class PaletteDrag {
    var origin = Offset.Zero
    var at = Offset.Zero
}
