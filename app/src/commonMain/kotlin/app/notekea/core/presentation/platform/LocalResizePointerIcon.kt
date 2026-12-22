package app.notekea.core.presentation.platform

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.input.pointer.PointerIcon

/**
 * The pointer over a horizontal resize handle; common Compose has no resize cursor, so the desktop window provides it
 * and others fall back to the hand.
 */
val LocalResizePointerIcon = staticCompositionLocalOf { PointerIcon.Hand }
