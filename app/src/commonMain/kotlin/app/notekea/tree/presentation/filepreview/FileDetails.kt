package app.notekea.tree.presentation.filepreview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.notes.domain.AttachmentKind
import app.notekea.core.notes.domain.NoteFile
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.components.NotekeaButtonStyle
import app.notekea.core.presentation.designsystem.components.attachments.NotekeaAttachmentImage
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.resources.Res
import app.notekea.resources.file_panel_image_size
import app.notekea.resources.file_panel_open
import app.notekea.resources.file_panel_unreadable
import app.notekea.tree.presentation.model.VaultTreeIntent
import app.notekea.tree.presentation.view.revealLabel
import org.jetbrains.compose.resources.stringResource

private const val CONTENT_MAX_WIDTH_DP = 640
private const val PREVIEW_HEIGHT = 120
private const val PREVIEW_PANEL_HEIGHT_DP = 420
private const val PREVIEW_PANEL_WIDTH_DP = 520
private const val PREVIEW_WIDTH = 240

/**
 * A file of the vault that is not a note, selected in the tree: its name and folder, then the
 * picture itself (with its size in pixels), or why an image cannot be shown; below, Open with its app (the way to see a
 * PDF or any other file) and Show in the file manager.
 */
@Composable
internal fun FileDetails(
    preview: FilePreview,
    platformConventions: PlatformConventions,
    onIntent: (VaultTreeIntent) -> Unit
) {
    val path = preview.file.path

    val open = { onIntent(VaultTreeIntent.OnFileOpen(path)) }

    Column(
        Modifier
            .verticalScroll(state = rememberScrollState())
            .widthIn(max = CONTENT_MAX_WIDTH_DP.dp)
            .padding(
                NotekeaDimensions.SpacingXxl,
                NotekeaDimensions.SpacingXxl + NotekeaDimensions.SpacingL
            ),
        Arrangement.spacedBy(NotekeaDimensions.SpacingM)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingXs)) {
            Text(path.name, style = MaterialTheme.typography.headlineSmall)

            Text(
                detailLine(preview),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        val image = preview.image

        if (image != null) {
            NotekeaAttachmentImage(image, path.name)
        } else if (preview.isUnreadable) {
            Text(stringResource(Res.string.file_panel_unreadable))
        }

        Row(horizontalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingS)) {
            NotekeaButton(
                stringResource(Res.string.file_panel_open),
                open
            )

            NotekeaButton(
                stringResource(
                    revealLabel(platformConventions.operatingSystem)
                ),
                { onIntent(VaultTreeIntent.OnRevealRequest(path)) },
                style = NotekeaButtonStyle.SECONDARY
            )
        }
    }
}

/** The folder the file is in, and the size of a picture: `attachments · Image · 480 × 240`. */
@Composable
private fun detailLine(preview: FilePreview): String {
    val folder = preview.file.path.parent
        ?.takeUnless { it.isRoot }
        ?.value

    val size = preview.image?.let {
        stringResource(Res.string.file_panel_image_size, it.width, it.height)
    }

    return listOfNotNull(folder, size).joinToString(DETAIL_SEPARATOR)
}

private const val DETAIL_SEPARATOR = " · "

@Preview
@Composable
private fun FileDetailsPreview() {
    NotekeaPreviewThemes {
        Box(
            Modifier
                .width(
                    width = PREVIEW_PANEL_WIDTH_DP.dp
                ).height(PREVIEW_PANEL_HEIGHT_DP.dp)
        ) {
            FileDetails(
                FilePreview(
                    NoteFile(
                        RelativePath("attachments/Arepas plate.png"),
                        null,
                        null
                    ),
                    AttachmentKind.IMAGE,
                    ImageBitmap(
                        PREVIEW_WIDTH,
                        PREVIEW_HEIGHT,
                        ImageBitmapConfig.Argb8888
                    )
                ),
                PreviewPlatformConventions.linux,
                {}
            )
        }
    }
}
