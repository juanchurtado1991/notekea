package app.notekea.feature.ai.presentation.manager

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import app.notekea.core.designsystem.components.NotekeaButton
import app.notekea.core.designsystem.components.NotekeaButtonStyle
import app.notekea.core.designsystem.theme.NotekeaDimensions
import app.notekea.core.download.domain.InstallProgress
import app.notekea.core.download.presentation.InstallationView
import app.notekea.core.ui.text.formatBytes
import app.notekea.resources.Res
import app.notekea.resources.models_delete
import app.notekea.resources.models_download
import app.notekea.resources.models_download_size
import app.notekea.resources.models_download_size_with_search
import app.notekea.resources.models_in_use
import app.notekea.resources.models_progress_label
import app.notekea.resources.models_search_missing
import app.notekea.resources.models_use
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ModelActions(
    row: ModelRow,
    status: ModelStatus,
    isFeatured: Boolean,
    onIntent: (ModelManagerIntent) -> Unit,
    searchBytes: Long,
    modifier: Modifier = Modifier
) {
    // A model this computer cannot run is never offered, only deleted when it is already here.
    val isOffered = row.fits || row.isInstalled

    when (status) {
        is ModelStatus.Installing -> {
            Installation(row, status.progress, status.isPaused, onIntent, modifier)
        }

        is ModelStatus.Failed -> {
            Installation(row, InstallProgress.Failed(status.error), false, onIntent, modifier)
        }

        else -> {
            if (isOffered) {
                ActionRow(
                    row,
                    status,
                    searchBytes = searchBytes,
                    isFeatured = isFeatured,
                    onIntent = onIntent,
                    modifier = modifier
                )
            }
        }
    }
}

@Composable
private fun Installation(
    row: ModelRow,
    progress: InstallProgress,
    isPaused: Boolean,
    onIntent: (ModelManagerIntent) -> Unit,
    modifier: Modifier
) = InstallationView(
    progress,
    isPaused,
    stringResource(Res.string.models_progress_label),
    { onIntent(ModelManagerIntent.OnInstall(row.size)) },
    { onIntent(ModelManagerIntent.OnPause) },
    { onIntent(ModelManagerIntent.OnCancel) },
    modifier
)

@Composable
private fun ActionRow(
    row: ModelRow,
    status: ModelStatus,
    isFeatured: Boolean,
    onIntent: (ModelManagerIntent) -> Unit,
    modifier: Modifier,
    searchBytes: Long
) {
    Row(
        modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingS)
    ) {
        val statusText = when (status) {
            ModelStatus.InUse -> stringResource(Res.string.models_in_use)
            ModelStatus.Installed -> formatBytes(row.downloadBytes)
            else -> downloadText(row, searchBytes)
        }

        val statusColor = if (status == ModelStatus.InUse) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }

        Text(
            statusText,
            Modifier.weight(1f),
            style = MaterialTheme.typography.bodySmall,
            color = statusColor
        )

        ActionButtons(row, status, isFeatured, onIntent)
    }
}

@Composable
private fun ActionButtons(
    row: ModelRow,
    status: ModelStatus,
    isFeatured: Boolean,
    onIntent: (ModelManagerIntent) -> Unit
) {
    when (status) {
        ModelStatus.NotInstalled, ModelStatus.Incomplete -> {
            if (row.fits) {
                NotekeaButton(
                    stringResource(Res.string.models_download),
                    { onIntent(ModelManagerIntent.OnInstall(row.size)) },
                    style = if (isFeatured) NotekeaButtonStyle.PRIMARY else NotekeaButtonStyle.SECONDARY
                )
            }
        }

        ModelStatus.Installed -> {
            if (row.fits) {
                NotekeaButton(
                    stringResource(Res.string.models_use),
                    { onIntent(ModelManagerIntent.OnUse(row.size)) },
                    style = NotekeaButtonStyle.SECONDARY
                )
            }
        }

        else -> {}
    }

    if (row.isInstalled) {
        NotekeaButton(
            stringResource(Res.string.models_delete),
            { onIntent(ModelManagerIntent.OnDeleteAsk(row.size)) },
            style = NotekeaButtonStyle.TEXT
        )
    }
}

@Composable
private fun downloadText(row: ModelRow, searchBytes: Long): String = when {
    row.isInstalled -> stringResource(Res.string.models_search_missing, formatBytes(searchBytes))

    searchBytes == 0L -> stringResource(Res.string.models_download_size, formatBytes(row.downloadBytes))

    else -> stringResource(
        Res.string.models_download_size_with_search,
        formatBytes(row.downloadBytes + searchBytes),
        formatBytes(searchBytes)
    )
}
