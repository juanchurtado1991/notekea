package app.notekea.feature.tree.presentation.filepreview

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.IntSize
import app.notekea.core.notes.domain.files.NoteFile

data class FilePreview(
    val file: NoteFile,
    val image: ImageBitmap? = null,
    val isUnreadable: Boolean = false,
    val size: IntSize? = image?.let { IntSize(it.width, it.height) }
)
