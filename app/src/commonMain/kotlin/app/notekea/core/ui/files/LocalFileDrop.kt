package app.notekea.core.ui.files

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier

val LocalFileDrop = staticCompositionLocalOf<(FileDropHandlers) -> Modifier> {
    { Modifier }
}
