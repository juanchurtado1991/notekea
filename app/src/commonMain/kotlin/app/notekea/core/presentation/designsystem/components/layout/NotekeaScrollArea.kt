package app.notekea.core.presentation.designsystem.components.layout

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Dp

/** [content] in a vertically scrolling column with a [NotekeaScrollbar] shown only while there is more to see. */
@Composable
fun NotekeaScrollArea(
    state: ScrollState,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Layout(
        {
            content()
            NotekeaScrollbar(state)
        },
        modifier,
        ScrollAreaMeasurePolicy
    )
}

/**
 * [NotekeaScrollArea] for a lazy list; a parent that measures it needs [contentHeight], since a lazy list cannot tell
 * its own height.
 */
@Composable
fun NotekeaLazyScrollArea(
    state: LazyListState,
    modifier: Modifier = Modifier,
    contentHeight: Dp? = null,
    content: @Composable () -> Unit
) {
    Layout(
        {
            content()
            NotekeaLazyScrollbar(state)
        },
        modifier,
        remember(contentHeight) {
            contentHeight?.let { KnownHeightMeasurePolicy(it) } ?: ScrollAreaMeasurePolicy
        }
    )
}
