package app.notekea.core.presentation.designsystem.components.tabs

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset

/**
 * A tab being dragged: [index] is its place when the drag began, [start] the press in the window and [travel] the move
 * since. Let go on the row, it glides to [landing] and waits for the strip to take the new order.
 */
internal class TabDrag(
    val index: Int,
    val keys: List<Any>,
    val start: Offset
) {
    var travel by mutableStateOf(Offset.Zero)
    var landing by mutableStateOf<Int?>(null)

    val pointer: Offset get() = start + travel
}
