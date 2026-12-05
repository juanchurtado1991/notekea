package app.notekea.core.presentation.platform

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier

/**
 * What an element does with files dragged from the system's file manager: [onDrop] takes their paths, and [onOver]
 * is told true while a drag carrying files is over it and false once it leaves or ends.
 */
class FileDropHandlers(
    val onDrop: (List<String>) -> Unit,
    val onOver: (Boolean) -> Unit = {}
)

/**
 * Makes an element accept files dropped from the system's file manager: given its [FileDropHandlers], it returns the
 * modifier that listens for them. The desktop window provides it; elsewhere nothing can be dropped.
 */
val LocalFileDrop = staticCompositionLocalOf<(FileDropHandlers) -> Modifier> {
    { Modifier }
}
