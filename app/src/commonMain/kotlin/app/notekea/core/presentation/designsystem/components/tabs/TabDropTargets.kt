package app.notekea.core.presentation.designsystem.components.tabs

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect

internal class TabDropTargets {
    var row: Rect = Rect.Zero
    val places = mutableMapOf<Int, Rect>()
    var drag by mutableStateOf<TabDrag?>(null)

    fun dragOf(keys: List<Any>): TabDrag? = drag?.takeIf { it.keys == keys }

    fun slotOf(drag: TabDrag): Int {
        drag.landing?.let {
            return it
        }

        if (!row.contains(drag.pointer)) return drag.index

        return places
            .filterKeys {
                it != drag.index && it < drag.keys.size
            }.values
            .count { it.center.x < drag.pointer.x }
    }

    fun shiftOf(index: Int, drag: TabDrag): Float {
        val slot = slotOf(drag)
        val width = places[drag.index]?.width ?: 0f

        return when {
            index in (drag.index + 1)..slot -> -width
            index in slot..<drag.index -> width
            else -> 0f
        }
    }

    fun offsetOf(drag: TabDrag): Offset = when {
        drag.landing != null || !row.contains(drag.pointer) -> drag.travel
        else -> Offset(drag.travel.x, 0f)
    }

    fun glideTo(slot: Int, drag: TabDrag): Float {
        val from = places[drag.index] ?: return 0f
        val to = places[slot] ?: return 0f
        return if (slot > drag.index) to.right - from.right else to.left - from.left
    }
}
