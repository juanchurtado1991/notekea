package app.notekea.core.presentation.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp

/**
 * The system title bar when content runs under it (macOS): its [height], the [leading] width the window buttons take
 * (none once a sidebar is there), and a [dragArea] that moves the window.
 */
@Immutable
class TitleBarSpace(
    val height: Dp,
    val leading: Dp,
    val dragArea: @Composable (Modifier) -> Unit
) {
    /** The same title bar for content that starts [leading] after the window's edge. */
    fun withLeading(leading: Dp): TitleBarSpace = TitleBarSpace(
        height,
        leading,
        dragArea
    )
}
