package app.notekea.feature.tree.presentation.filepreview

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import app.notekea.core.common.files.RelativePath
import app.notekea.core.designsystem.theme.NotekeaColors
import app.notekea.core.designsystem.theme.NotekeaIcons
import app.notekea.core.notes.domain.attachments.AttachmentKind
import app.notekea.core.notes.domain.files.KnownFiles

private const val PDF_EXTENSION = "pdf"

fun fileIconOf(path: RelativePath): ImageVector = when {
    AttachmentKind.of(name = path.name) == AttachmentKind.IMAGE -> NotekeaIcons.ImageFile
    KnownFiles.isMedia(path) -> NotekeaIcons.MediaFile
    else -> NotekeaIcons.OtherFile
}

@Composable
fun fileTintOf(path: RelativePath): Color? = when {
    path.isMarkdown -> null
    AttachmentKind.of(name = path.name) == AttachmentKind.IMAGE -> NotekeaColors.fileImage
    extensionOf(path = path) == PDF_EXTENSION -> NotekeaColors.filePdf
    KnownFiles.isMedia(path) -> NotekeaColors.fileMedia
    else -> null
}

private fun extensionOf(path: RelativePath): String = path.extension.lowercase()
