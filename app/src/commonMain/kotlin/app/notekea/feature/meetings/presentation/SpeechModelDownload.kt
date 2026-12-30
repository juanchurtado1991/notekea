package app.notekea.feature.meetings.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.notekea.core.designsystem.components.NotekeaButton
import app.notekea.core.designsystem.components.NotekeaButtonStyle
import app.notekea.core.designsystem.components.NotekeaMutedText
import app.notekea.core.designsystem.theme.NotekeaDimensions
import app.notekea.core.download.presentation.InstallationView
import app.notekea.core.ui.text.formatBytes
import app.notekea.feature.meetings.domain.SpeechModelState
import app.notekea.resources.Res
import app.notekea.resources.meetings_model_download
import app.notekea.resources.meetings_model_needed
import app.notekea.resources.meetings_model_progress
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SpeechModelDownload(
    model: SpeechModelState,
    onIntent: (MeetingsIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier, Arrangement.spacedBy(NotekeaDimensions.SpacingS)) {
        NotekeaMutedText(stringResource(Res.string.meetings_model_needed))

        val installation = model.installation

        if (installation == null) {
            NotekeaButton(
                stringResource(Res.string.meetings_model_download, formatBytes(model.downloadBytes)),
                { onIntent(MeetingsIntent.OnModelInstall) },
                style = NotekeaButtonStyle.SECONDARY
            )
        } else {
            InstallationView(
                installation.progress,
                installation.isPaused,
                stringResource(Res.string.meetings_model_progress),
                { onIntent(MeetingsIntent.OnModelInstall) },
                { onIntent(MeetingsIntent.OnModelPause) },
                { onIntent(MeetingsIntent.OnModelCancel) }
            )
        }
    }
}
