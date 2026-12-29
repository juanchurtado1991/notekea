package app.notekea.ai.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.download.domain.DownloadError
import app.notekea.core.download.domain.InstallProgress
import app.notekea.core.download.domain.InstallSession
import app.notekea.core.llm.domain.ModelSize
import app.notekea.core.presentation.designsystem.components.feedback.NotekeaStatusRing
import app.notekea.core.presentation.designsystem.components.layout.NotekeaStatusLabel
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.resources.Res
import app.notekea.resources.models_status_downloading
import app.notekea.resources.models_status_failed
import app.notekea.resources.models_status_paused
import app.notekea.resources.models_status_tooltip
import app.notekea.resources.models_status_verifying
import org.jetbrains.compose.resources.stringResource

private const val PERCENT = 100
private const val PREVIEW_DONE = 420L
private const val PREVIEW_TOTAL = 1_000L

/** The model installation in the status bar, a click opens Settings → AI model; nothing when no model installs. */
@Composable
fun ModelDownloadStatus(state: ModelDownloadState, onIntent: (ModelDownloadIntent) -> Unit) {
    val session = state.session ?: return
    val fraction = state.fraction
    val percent = ((fraction ?: 0f) * PERCENT).toInt()
    val onClick = { onIntent(ModelDownloadIntent.OnOpen) }
    val tooltip = stringResource(Res.string.models_status_tooltip)

    val text = when {
        session.progress is InstallProgress.Failed -> {
            stringResource(Res.string.models_status_failed)
        }

        session.progress == InstallProgress.Verifying -> {
            stringResource(Res.string.models_status_verifying)
        }

        session.isPaused -> {
            stringResource(Res.string.models_status_paused, percent)
        }

        fraction != null -> {
            stringResource(Res.string.models_status_downloading, percent)
        }

        else -> {
            return
        }
    }

    val isRunning = fraction != null && !session.isPaused

    NotekeaStatusLabel(
        text,
        icon = NotekeaIcons.FeatureAi.takeUnless { isRunning },
        tooltip = tooltip,
        onClick = onClick,
        leading = if (isRunning) ({ NotekeaStatusRing(fraction) }) else null
    )
}

@Preview
@Composable
private fun ModelDownloadStatusPreview() {
    val downloading = InstallSession(
        ModelSize.STANDARD,
        InstallProgress.Downloading(PREVIEW_DONE, PREVIEW_TOTAL)
    )

    NotekeaPreviewThemes {
        Column {
            listOf(
                downloading,
                downloading.copy(isPaused = true),
                downloading.copy(progress = InstallProgress.Verifying),
                downloading.copy(progress = InstallProgress.Failed(DownloadError.Network))
            ).forEach {
                ModelDownloadStatus(ModelDownloadState(it), {})
            }
        }
    }
}
