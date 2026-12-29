package app.notekea.core.download.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.download.domain.DownloadError
import app.notekea.core.download.domain.InstallProgress
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.components.NotekeaButtonStyle
import app.notekea.core.presentation.designsystem.components.NotekeaMutedText
import app.notekea.core.presentation.designsystem.components.feedback.ErrorBanner
import app.notekea.core.presentation.designsystem.components.feedback.NotekeaProgressBar
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.formatBytes
import app.notekea.core.presentation.formatSpeed
import app.notekea.core.presentation.platform.textString
import app.notekea.resources.Res
import app.notekea.resources.download_cancel
import app.notekea.resources.download_error_checksum
import app.notekea.resources.download_error_disk
import app.notekea.resources.download_error_network
import app.notekea.resources.download_error_storage
import app.notekea.resources.download_pause
import app.notekea.resources.download_paused
import app.notekea.resources.download_progress
import app.notekea.resources.download_progress_speed
import app.notekea.resources.download_resume
import app.notekea.resources.download_retry
import app.notekea.resources.download_verifying

private const val PREVIEW_DONE = 1_400_000_000L
private const val PREVIEW_TOTAL = 3_180_000_000L
private const val PREVIEW_WIDTH_DP = 420
private const val PREVIEW_LABEL = "Downloading"

/**
 * An installation under way: its bar, what is done of it, Pause or Resume and Cancel, and why it failed. The SHA-256
 * check cannot be paused; a total of 0 (files not known yet) shows a moving bar.
 */
@Composable
fun InstallationView(
    progress: InstallProgress,
    isPaused: Boolean,
    label: String,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (progress is InstallProgress.Failed) return Failure(progress.error, onStart, onCancel, modifier)

    val downloading = (progress as? InstallProgress.Downloading)?.takeIf { it.totalBytes > 0 }

    Column(modifier, Arrangement.spacedBy(NotekeaDimensions.SpacingS)) {
        NotekeaProgressBar(fraction = downloading?.fraction, label = label, modifier = Modifier.fillMaxWidth())

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingS)
        ) {
            NotekeaMutedText(progressText(progress, isPaused).orEmpty(), Modifier.weight(1f))

            if (downloading != null) {
                NotekeaButton(
                    textString(if (isPaused) Res.string.download_resume else Res.string.download_pause),
                    if (isPaused) onStart else onPause,
                    style = NotekeaButtonStyle.SECONDARY
                )

                CancelButton(onCancel)
            }
        }
    }
}

// What was downloaded is kept for another try until it is given up.
@Composable
private fun Failure(error: DownloadError, onStart: () -> Unit, onCancel: () -> Unit, modifier: Modifier) {
    ErrorBanner(
        downloadErrorMessage(error),
        modifier,
        action = {
            NotekeaButton(textString(Res.string.download_retry), onStart, style = NotekeaButtonStyle.SECONDARY)
            CancelButton(onCancel)
        }
    )
}

@Composable
private fun CancelButton(onCancel: () -> Unit) =
    NotekeaButton(textString(Res.string.download_cancel), onCancel, style = NotekeaButtonStyle.TEXT)

@Composable
private fun progressText(progress: InstallProgress, isPaused: Boolean): String? {
    val downloading = progress as? InstallProgress.Downloading
        ?: return textString(Res.string.download_verifying)

    if (downloading.totalBytes == 0L) return null
    val done = formatBytes(downloading.doneBytes)
    val total = formatBytes(downloading.totalBytes)
    val speed = downloading.bytesPerSecond

    return when {
        isPaused -> {
            textString(Res.string.download_paused, done, total)
        }

        speed == null -> {
            textString(Res.string.download_progress, done, total)
        }

        else -> {
            textString(
                resource = Res.string.download_progress_speed,
                done,
                total,
                formatSpeed(speed)
            )
        }
    }
}

/** Why a download failed, and what to do. */
@Composable
fun downloadErrorMessage(error: DownloadError): String = when (error) {
    DownloadError.ChecksumMismatch -> {
        textString(Res.string.download_error_checksum)
    }

    DownloadError.Network -> {
        textString(Res.string.download_error_network)
    }

    DownloadError.Storage -> {
        textString(Res.string.download_error_storage)
    }

    is DownloadError.NotEnoughDisk -> {
        textString(
            resource = Res.string.download_error_disk,
            formatBytes(error.neededBytes)
        )
    }
}

@Preview
@Composable
private fun downloadErrorMessagePreview() {
    NotekeaPreviewThemes { NotekeaMutedText(downloadErrorMessage(DownloadError.NotEnoughDisk(PREVIEW_TOTAL))) }
}

@Preview
@Composable
private fun InstallationViewPreview() {
    val downloading = InstallProgress.Downloading(PREVIEW_DONE, PREVIEW_TOTAL)

    NotekeaPreviewThemes {
        Column(Modifier.width(PREVIEW_WIDTH_DP.dp), Arrangement.spacedBy(NotekeaDimensions.SpacingM)) {
            listOf(
                downloading,
                InstallProgress.Verifying,
                InstallProgress.Failed(DownloadError.Network)
            ).forEach { InstallationView(it, false, PREVIEW_LABEL, {}, {}, {}) }
        }
    }
}
