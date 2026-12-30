package app.notekea.core.presentation.platform

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier

val LocalFileDrop = staticCompositionLocalOf<(FileDropHandlers) -> Modifier> {
    { Modifier }
}
