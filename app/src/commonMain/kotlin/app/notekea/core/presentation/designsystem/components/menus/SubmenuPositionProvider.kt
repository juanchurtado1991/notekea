package app.notekea.core.presentation.designsystem.components.menus

import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.PopupPositionProvider

class SubmenuPositionProvider : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset {
        val fitsRight = anchorBounds.right + popupContentSize.width <= windowSize.width
        val x = if (fitsRight) anchorBounds.right else anchorBounds.left - popupContentSize.width

        val y = anchorBounds.top.coerceAtMost(windowSize.height - popupContentSize.height)

        return IntOffset(x.coerceAtLeast(0), y.coerceAtLeast(0))
    }
}
