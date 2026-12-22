package app.notekea.tree.presentation.filepreview

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.IntSize
import app.notekea.core.notes.domain.NoteFile

/**
 * A file that is not a note, selected in the tree and shown beside it: its [image] when it is a
 * picture Notekea can draw, null for other files and for an image that cannot be read ([isUnreadable]). [size] is the
 * picture's own, which the [image] of a large one is not.
 */
data class FilePreview(
    val file: NoteFile,
    val image: ImageBitmap? = null,
    val isUnreadable: Boolean = false,
    val size: IntSize? = image?.let { IntSize(it.width, it.height) }
)
