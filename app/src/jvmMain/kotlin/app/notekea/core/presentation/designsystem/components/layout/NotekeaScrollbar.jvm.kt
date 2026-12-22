package app.notekea.core.presentation.designsystem.components.layout

import androidx.compose.foundation.HorizontalScrollbar
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.ScrollbarStyle
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private const val HOVER_ALPHA = 0.6f
private const val HOVER_MILLIS = 150
private const val IDLE_ALPHA = 0.3f
private const val MIN_THUMB_DP = 24
private const val FULL_ROUND = 50
private const val THICKNESS_DP = 6

@Composable
actual fun NotekeaScrollbar(state: ScrollState, modifier: Modifier) {
    VerticalScrollbar(
        rememberScrollbarAdapter(state),
        modifier,
        style = style()
    )
}

@Composable
actual fun NotekeaHorizontalScrollbar(state: ScrollState, modifier: Modifier) {
    HorizontalScrollbar(
        rememberScrollbarAdapter(state),
        modifier,
        style = style()
    )
}

@Composable
actual fun NotekeaLazyScrollbar(state: LazyListState, modifier: Modifier) {
    VerticalScrollbar(
        rememberScrollbarAdapter(state),
        modifier,
        style = style()
    )
}

/** A rounded thumb in the muted color, faint until hovered. */
@Composable
private fun style(): ScrollbarStyle {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant

    return ScrollbarStyle(
        MIN_THUMB_DP.dp,
        THICKNESS_DP.dp,
        RoundedCornerShape(FULL_ROUND),
        HOVER_MILLIS,
        muted.copy(IDLE_ALPHA),
        muted.copy(HOVER_ALPHA)
    )
}
