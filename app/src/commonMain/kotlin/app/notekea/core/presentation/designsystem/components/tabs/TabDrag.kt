package app.notekea.core.presentation.designsystem.components.tabs

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset

internal class TabDrag(
    val index: Int,
    val keys: List<Any>,
    val start: Offset
) {
    var travel by mutableStateOf(Offset.Zero)
    var landing by mutableStateOf<Int?>(null)

    val pointer: Offset get() = start + travel
}
