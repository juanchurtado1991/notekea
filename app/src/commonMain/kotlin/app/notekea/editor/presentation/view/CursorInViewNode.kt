package app.notekea.editor.presentation.view

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.relocation.BringIntoViewModifierNode
import app.notekea.editor.presentation.view.EditorPageState.Companion.LEADING_ITEMS
import kotlin.math.roundToInt

/** What [cursorInView] does when the text field asks for its cursor. */
internal class CursorInViewNode(
    var page: EditorPageState
) : Modifier.Node(), BringIntoViewModifierNode {
    @OptIn(ExperimentalFoundationApi::class)
    override suspend fun bringIntoView(
        childCoordinates: LayoutCoordinates,
        boundsProvider: () -> Rect?
    ) {
        val list = page.listPlace?.takeIf { it.isAttached } ?: return
        val bounds = boundsProvider()?.takeIf { childCoordinates.isAttached } ?: return
        val corner = list.localPositionOf(childCoordinates, relativeToSource = bounds.topLeft)

        val distance = EditorBringIntoViewSpec.calculateScrollDistance(
            offset = corner.y - page.toolbarHeight,
            size = bounds.height,
            containerSize = list.size.height - page.toolbarHeight
        )

        if (distance != 0f) scroll(distance = distance)
    }

    /** Asks for the page's new place: the field also calls while it is laid out, when the list cannot scroll. */
    private fun scroll(distance: Float) {
        val list = page.listState

        // The toolbar above the blocks is pinned: its place does not say how far the page is.
        val item = list.layoutInfo.visibleItemsInfo.firstOrNull { it.index >= LEADING_ITEMS }
            ?: return

        list.requestScrollToItem(
            index = item.index,
            scrollOffset = distance.roundToInt() - item.offset
        )
    }
}
