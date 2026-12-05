package app.notekea.core.presentation.platform

import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.DragData
import androidx.compose.ui.draganddrop.dragData
import java.net.URI
import kotlin.io.path.toPath

/**
 * [LocalFileDrop] on the desktop: the element takes a drag that carries files, says while one is over it, and a drop
 * gives their paths, read from the `file:` addresses the system hands over.
 */
@OptIn(ExperimentalComposeUiApi::class)
fun awtFileDrop(handlers: FileDropHandlers): Modifier = Modifier.dragAndDropTarget(
    shouldStartDragAndDrop = {
        it.dragData() is DragData.FilesList
    },
    target = object : DragAndDropTarget {
        override fun onEntered(event: DragAndDropEvent) = handlers.onOver(true)

        override fun onExited(event: DragAndDropEvent) = handlers.onOver(false)

        override fun onEnded(event: DragAndDropEvent) = handlers.onOver(false)

        override fun onDrop(event: DragAndDropEvent): Boolean {
            val files = (event.dragData() as? DragData.FilesList)?.readFiles().orEmpty()

            val paths = files.mapNotNull {
                runCatching { URI(it).toPath().toString() }.getOrNull()
            }

            if (paths.isNotEmpty()) handlers.onDrop(paths)

            return paths.isNotEmpty()
        }
    }
)
