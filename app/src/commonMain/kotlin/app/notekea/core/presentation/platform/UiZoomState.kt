package app.notekea.core.presentation.platform

import androidx.compose.runtime.Immutable
import app.notekea.core.appearance.domain.UiZoomLevels

/** The window's zoom as screens see it; [resetHint] is the shortcut that resets it. */
@Immutable
data class UiZoomState(
    val scale: Float = UiZoomLevels.DEFAULT,
    val onReset: () -> Unit = {},
    val resetHint: String = ""
) {
    val isZoomed: Boolean get() = scale != UiZoomLevels.DEFAULT
}
