package app.notekea.core.ui.zoom

import androidx.compose.runtime.Immutable
import app.notekea.core.appearance.domain.UiZoomLevels

@Immutable
data class UiZoomState(
    val scale: Float = UiZoomLevels.DEFAULT,
    val onReset: () -> Unit = {},
    val resetHint: String = ""
) {
    val isZoomed: Boolean get() = scale != UiZoomLevels.DEFAULT
}
