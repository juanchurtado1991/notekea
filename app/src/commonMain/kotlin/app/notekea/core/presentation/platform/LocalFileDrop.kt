package app.notekea.core.presentation.platform

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier

/**
 * Turns [FileDropHandlers] into a modifier that accepts files dropped from the system's file manager; only the desktop
 * window provides it.
 */
val LocalFileDrop = staticCompositionLocalOf<(FileDropHandlers) -> Modifier> {
    { Modifier }
}
