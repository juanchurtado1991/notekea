package app.notekea.core.presentation.platform

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.input.pointer.PointerIcon

/** Common Compose has no resize cursor, so only the desktop window provides it. */
val LocalResizePointerIcon = staticCompositionLocalOf { PointerIcon.Hand }
