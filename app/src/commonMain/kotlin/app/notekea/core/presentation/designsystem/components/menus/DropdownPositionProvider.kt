package app.notekea.core.presentation.designsystem.components.menus

import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.PopupPositionProvider

/**
 * Places a dropdown under its anchor, start edges aligned; above it when there is no room below, and shifted left to
 * stay inside the window.
 */
class DropdownPositionProvider(private val gap: Int = 0) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset {
        val below = anchorBounds.bottom + gap
        val fitsBelow = below + popupContentSize.height <= windowSize.height
        val y = if (fitsBelow) below else anchorBounds.top - gap - popupContentSize.height

        val x = anchorBounds.left.coerceAtMost(
            windowSize.width - popupContentSize.width
        )

        return IntOffset(
            x.coerceAtLeast(0),
            y.coerceAtLeast(0)
        )
    }
}
