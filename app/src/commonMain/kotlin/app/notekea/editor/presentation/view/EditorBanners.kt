package app.notekea.editor.presentation.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.download.presentation.downloadErrorMessage
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.presentation.notesErrorMessage
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.components.NotekeaButtonStyle
import app.notekea.core.presentation.designsystem.components.NotekeaMutedText
import app.notekea.core.presentation.designsystem.components.feedback.ErrorBanner
import app.notekea.core.presentation.designsystem.components.feedback.NotekeaProgressBar
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.editor.domain.CompressError
import app.notekea.editor.presentation.model.EditorConflict
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.model.EditorPreviewData
import app.notekea.editor.presentation.model.EditorState
import app.notekea.editor.presentation.model.VideoCompression
import app.notekea.resources.Res
import app.notekea.resources.editor_close
import app.notekea.resources.editor_conflict_message
import app.notekea.resources.editor_deleted_message
import app.notekea.resources.editor_keep_mine
import app.notekea.resources.editor_load_failed
import app.notekea.resources.editor_load_theirs
import app.notekea.resources.editor_restore
import app.notekea.resources.editor_retry
import app.notekea.resources.editor_save_failed
import app.notekea.resources.video_compress_cancel
import app.notekea.resources.video_compress_downloading
import app.notekea.resources.video_compress_failed
import app.notekea.resources.video_compress_progress
import app.notekea.resources.video_compress_tool_unavailable
import org.jetbrains.compose.resources.stringResource

private const val PREVIEW_WIDTH_DP = 720

/**
 * The editor's questions and problems above the note: a note that could not be opened, an outside change over unsaved
 * edits, a deleted note, a failed save, a file that could not be attached, opened or located.
 */
@Composable
internal fun EditorBanners(
    state: EditorState,
    platformConventions: PlatformConventions,
    onIntent: (EditorIntent) -> Unit
) {
    Column(
        Modifier.padding(
            NotekeaDimensions.SpacingM,
            NotekeaDimensions.SpacingXs
        ),
        Arrangement.spacedBy(NotekeaDimensions.SpacingS)
    ) {
        if (state.loadError != null) {
            ErrorBanner(stringResource(Res.string.editor_load_failed)) {
                BannerAction(stringResource(Res.string.editor_retry)) {
                    onIntent(EditorIntent.OnRetryOpen)
                }
            }
        }

        if (state.hasConflict) ConflictBanner(onIntent)
        if (state.isDeleted) DeletedBanner(onIntent)

        state.saveError?.let { error ->
            ErrorBanner(
                stringResource(
                    Res.string.editor_save_failed,
                    notesErrorMessage(error, platformConventions)
                )
            )
        }

        state.videoCompression?.let { compression ->
            CompressionBanner(
                compression,
                { onIntent(EditorIntent.OnVideoCompressionCancel) }
            )
        }

        state.compressError?.let { error ->
            ErrorBanner(compressErrorMessage(error)) {
                BannerAction(stringResource(Res.string.editor_close)) {
                    onIntent(EditorIntent.OnCompressErrorDismiss)
                }
            }
        }

        state.actionError?.let { error ->
            ErrorBanner(
                notesErrorMessage(
                    error,
                    platformConventions
                )
            ) {
                BannerAction(stringResource(Res.string.editor_close)) {
                    onIntent(EditorIntent.OnActionErrorDismiss)
                }
            }
        }
    }
}

@Composable
private fun compressErrorMessage(error: CompressError): String = when (error) {
    CompressError.Failed -> {
        stringResource(Res.string.video_compress_failed)
    }

    is CompressError.ToolUnavailable -> {
        listOfNotNull(
            stringResource(Res.string.video_compress_tool_unavailable),
            error.reason?.let { downloadErrorMessage(it) }
        ).joinToString(" ")
    }
}

// A video over GitHub's 100 MB being made smaller, or FFmpeg downloaded for it the first time, with Cancel.
@Composable
private fun CompressionBanner(compression: VideoCompression, onCancel: () -> Unit) {
    val label = if (compression.isDownloading) {
        stringResource(Res.string.video_compress_downloading)
    } else {
        stringResource(resource = Res.string.video_compress_progress, compression.name)
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingM),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            Modifier.weight(1f),
            Arrangement.spacedBy(NotekeaDimensions.SpacingXs)
        ) {
            NotekeaMutedText(label)

            NotekeaProgressBar(
                label,
                compression.fraction,
                Modifier.fillMaxWidth()
            )
        }

        BannerAction(
            stringResource(Res.string.video_compress_cancel),
            onCancel
        )
    }
}

@Composable
private fun ConflictBanner(onIntent: (EditorIntent) -> Unit) {
    ErrorBanner(stringResource(Res.string.editor_conflict_message)) {
        BannerAction(stringResource(Res.string.editor_load_theirs)) {
            onIntent(EditorIntent.OnLoadTheirs)
        }

        BannerAction(stringResource(Res.string.editor_keep_mine)) {
            onIntent(EditorIntent.OnKeepMine)
        }
    }
}

@Composable
private fun DeletedBanner(onIntent: (EditorIntent) -> Unit) {
    ErrorBanner(stringResource(Res.string.editor_deleted_message)) {
        BannerAction(stringResource(Res.string.editor_close)) {
            onIntent(EditorIntent.OnCloseDeleted)
        }

        BannerAction(stringResource(Res.string.editor_restore)) {
            onIntent(EditorIntent.OnRestore)
        }
    }
}

@Composable
private fun BannerAction(text: String, onClick: () -> Unit) {
    NotekeaButton(
        text,
        onClick,
        Modifier.padding(start = NotekeaDimensions.SpacingS),
        NotekeaButtonStyle.SECONDARY
    )
}

@Preview
@Composable
private fun EditorBannersPreview() {
    NotekeaPreviewThemes {
        Column(Modifier.width(PREVIEW_WIDTH_DP.dp)) {
            EditorBanners(
                EditorPreviewData.state().copy(
                    loadError = NotesError.OperationFailed(EditorPreviewData.path.value),
                    conflict = EditorConflict(),
                    isDeleted = true,
                    saveError = NotesError.OperationFailed(EditorPreviewData.path.value)
                ),
                EditorPreviewData.platformConventions,
                {}
            )
        }
    }
}
