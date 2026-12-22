package app.notekea.ai.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.ai.domain.InstallProgress
import app.notekea.ai.domain.ModelSize
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.components.NotekeaButtonStyle
import app.notekea.core.presentation.designsystem.components.feedback.NotekeaProgressBar
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.formatBytes
import app.notekea.resources.Res
import app.notekea.resources.models_cancel
import app.notekea.resources.models_pause
import app.notekea.resources.models_paused
import app.notekea.resources.models_progress
import app.notekea.resources.models_progress_label
import app.notekea.resources.models_progress_speed
import app.notekea.resources.models_resume
import app.notekea.resources.models_verifying
import org.jetbrains.compose.resources.stringResource

private const val PREVIEW_DONE = 1_400_000_000L
private const val PREVIEW_TOTAL = 3_180_000_000L
private const val PREVIEW_WIDTH_DP = 420

/**
 * An installation under way: the bar, the gigabytes done of the total (or "Checking the file…" while its SHA-256 is
 * checked, when it cannot be paused), and Pause or Resume next to Cancel. Until the files to download are known (a
 * total of 0) the bar only moves.
 */
@Composable
internal fun ModelProgress(
    size: ModelSize,
    status: ModelStatus.Installing,
    onIntent: (ModelManagerIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    val downloading = (status.progress as? InstallProgress.Downloading)?.takeIf {
        it.totalBytes > 0
    }

    Column(
        modifier,
        Arrangement.spacedBy(NotekeaDimensions.SpacingS)
    ) {
        NotekeaProgressBar(
            fraction = downloading?.let {
                it.doneBytes.toFloat() / it.totalBytes.coerceAtLeast(1)
            },
            label = stringResource(Res.string.models_progress_label),
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingS)
        ) {
            Text(
                progressText(
                    status.progress,
                    status.isPaused
                ).orEmpty(),
                Modifier.weight(1f),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (downloading != null) {
                ProgressButtons(size, status.isPaused, onIntent)
            }
        }
    }
}

/** Pause or Resume, and Cancel, while the files download. */
@Composable
private fun ProgressButtons(
    size: ModelSize,
    isPaused: Boolean,
    onIntent: (ModelManagerIntent) -> Unit
) {
    NotekeaButton(
        stringResource(
            if (isPaused) Res.string.models_resume else Res.string.models_pause
        ),
        {
            onIntent(
                if (isPaused) {
                    ModelManagerIntent.OnInstall(
                        size
                    )
                } else {
                    ModelManagerIntent.OnPause
                }
            )
        },
        style = NotekeaButtonStyle.SECONDARY
    )

    NotekeaButton(
        stringResource(Res.string.models_cancel),
        { onIntent(ModelManagerIntent.OnCancel) },
        style = NotekeaButtonStyle.TEXT
    )
}

@Composable
private fun progressText(progress: InstallProgress, isPaused: Boolean): String? {
    val downloading = progress as? InstallProgress.Downloading
        ?: return stringResource(Res.string.models_verifying)

    if (downloading.totalBytes == 0L) return null
    val done = formatBytes(downloading.doneBytes)
    val total = formatBytes(downloading.totalBytes)
    val speed = downloading.bytesPerSecond

    return when {
        isPaused -> {
            stringResource(resource = Res.string.models_paused, done, total)
        }

        speed == null -> {
            stringResource(resource = Res.string.models_progress, done, total)
        }

        else -> {
            stringResource(
                resource = Res.string.models_progress_speed,
                done,
                total,
                formatSpeed(speed)
            )
        }
    }
}

@Preview
@Composable
private fun ModelProgressPreview() {
    NotekeaPreviewThemes {
        Column(Modifier.width(PREVIEW_WIDTH_DP.dp)) {
            listOf(false, true).forEach { isPaused ->
                ModelProgress(
                    ModelSize.STANDARD,
                    ModelStatus.Installing(
                        InstallProgress.Downloading(
                            PREVIEW_DONE,
                            PREVIEW_TOTAL
                        ),
                        isPaused
                    ),
                    {}
                )
            }

            ModelProgress(
                ModelSize.STANDARD,
                ModelStatus.Installing(
                    InstallProgress.Verifying,
                    false
                ),
                {}
            )
        }
    }
}
