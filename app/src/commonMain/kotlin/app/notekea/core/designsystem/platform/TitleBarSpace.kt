package app.notekea.core.designsystem.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp

@Immutable
class TitleBarSpace(
    val height: Dp,
    val leading: Dp,
    val dragArea: @Composable (Modifier) -> Unit
) {
    fun withLeading(leading: Dp): TitleBarSpace = TitleBarSpace(
        height,
        leading,
        dragArea
    )
}
