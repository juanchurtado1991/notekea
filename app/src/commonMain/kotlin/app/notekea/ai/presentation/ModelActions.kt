package app.notekea.ai.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.download.domain.DownloadError
import app.notekea.core.download.domain.InstallProgress
import app.notekea.core.download.presentation.InstallationView
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.components.NotekeaButtonStyle
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.formatBytes
import app.notekea.resources.Res
import app.notekea.resources.models_delete
import app.notekea.resources.models_download
import app.notekea.resources.models_download_size
import app.notekea.resources.models_download_size_with_search
import app.notekea.resources.models_in_use
import app.notekea.resources.models_progress_label
import app.notekea.resources.models_use
import org.jetbrains.compose.resources.stringResource

private const val PREVIEW_SEARCH_SHARE = 6
private const val PREVIEW_WIDTH_DP = 420

/** What can be done with [row] in its [status]; the [isFeatured] card's download is the primary button. */
@Composable
internal fun ModelActions(
    row: ModelRow,
    status: ModelStatus,
    isFeatured: Boolean,
    onIntent: (ModelManagerIntent) -> Unit,
    searchBytes: Long?,
    modifier: Modifier = Modifier
) {
    when (status) {
        is ModelStatus.Installing -> {
            Installation(row, status.progress, status.isPaused, onIntent, modifier)
        }

        is ModelStatus.Failed -> {
            Installation(row, InstallProgress.Failed(status.error), false, onIntent, modifier)
        }

        else -> {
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
    searchBytes: Long?
) {
    Row(
        modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingS)
    ) {
        val statusText = when (status) {
            ModelStatus.InUse -> stringResource(Res.string.models_in_use)
            ModelStatus.Installed -> formatBytes(row.downloadBytes)
            else -> downloadText(row.downloadBytes, searchBytes)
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

/** Download, or Use and Delete; nothing while another size installs. */
@Composable
private fun ActionButtons(
    row: ModelRow,
    status: ModelStatus,
    isFeatured: Boolean,
    onIntent: (ModelManagerIntent) -> Unit
) {
    when (status) {
        ModelStatus.NotInstalled -> {
            NotekeaButton(
                stringResource(Res.string.models_download),
                { onIntent(ModelManagerIntent.OnInstall(row.size)) },
                style = if (isFeatured) NotekeaButtonStyle.PRIMARY else NotekeaButtonStyle.SECONDARY
            )
        }

        ModelStatus.Installed -> {
            NotekeaButton(
                stringResource(Res.string.models_use),
                { onIntent(ModelManagerIntent.OnUse(row.size)) },
                style = NotekeaButtonStyle.SECONDARY
            )
        }

        else -> {}
    }

    val isInstalled = status == ModelStatus.Installed || status == ModelStatus.InUse

    if (isInstalled) {
        NotekeaButton(
            stringResource(Res.string.models_delete),
            { onIntent(ModelManagerIntent.OnDeleteAsk(row.size)) },
            style = NotekeaButtonStyle.TEXT
        )
    }
}

@Composable
private fun downloadText(
    downloadBytes: Long,
    searchBytes: Long?
): String = if (searchBytes == null) {
    stringResource(resource = Res.string.models_download_size, formatBytes(downloadBytes))
} else {
    stringResource(
        resource = Res.string.models_download_size_with_search,
        formatBytes(downloadBytes),
        formatBytes(searchBytes)
    )
}

@Preview
@Composable
private fun ModelActionsPreview() {
    NotekeaPreviewThemes {
        Column(
            Modifier.width(PREVIEW_WIDTH_DP.dp),
            Arrangement.spacedBy(NotekeaDimensions.SpacingM)
        ) {
            val row = ModelManagerSamples.medium

            listOf(
                ModelStatus.NotInstalled,
                ModelStatus.Installed,
                ModelStatus.InUse,
                ModelStatus.Waiting
            ).forEach {
                ModelActions(
                    row,
                    it,
                    true,
                    {},
                    row.downloadBytes / PREVIEW_SEARCH_SHARE
                )
            }

            ModelActions(
                row,
                ModelStatus.Failed(DownloadError.Network),
                true,
                {},
                null
            )
        }
    }
}
