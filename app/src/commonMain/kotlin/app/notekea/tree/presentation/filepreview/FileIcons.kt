package app.notekea.tree.presentation.filepreview

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import app.notekea.core.notes.domain.AttachmentKind
import app.notekea.core.notes.domain.KnownFiles
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.designsystem.theme.NotekeaColors
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons

private const val PDF_EXTENSION = "pdf"

/** The icon of a file that is not a note, by its kind: a picture, a sound or a video, or anything else (a PDF too). */
fun fileIconOf(path: RelativePath): ImageVector = when {
    AttachmentKind.of(name = path.name) == AttachmentKind.IMAGE -> NotekeaIcons.ImageFile
    KnownFiles.isMedia(path) -> NotekeaIcons.MediaFile
    else -> NotekeaIcons.OtherFile
}

/**
 * The color of a file's icon, so the kinds tell apart at a glance (pictures green, PDFs red, sounds and videos
 * violet); null for notes, folders and other files, which keep the muted icon color.
 */
@Composable
fun fileTintOf(path: RelativePath): Color? = when {
    path.isMarkdown -> null
    AttachmentKind.of(name = path.name) == AttachmentKind.IMAGE -> NotekeaColors.fileImage
    extensionOf(path = path) == PDF_EXTENSION -> NotekeaColors.filePdf
    KnownFiles.isMedia(path) -> NotekeaColors.fileMedia
    else -> null
}

private fun extensionOf(path: RelativePath): String = path.extension.lowercase()
