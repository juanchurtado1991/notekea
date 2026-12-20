package app.notekea.ai.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.ai.domain.ModelSize
import app.notekea.core.presentation.designsystem.components.NotekeaConfirmDialog
import app.notekea.core.presentation.designsystem.components.NotekeaSectionHeader
import app.notekea.core.presentation.designsystem.components.feedback.ErrorBanner
import app.notekea.core.presentation.designsystem.components.feedback.NotekeaProgressIndicator
import app.notekea.core.presentation.designsystem.components.feedback.NotekeaSpotlight
import app.notekea.core.presentation.designsystem.components.layout.NotekeaFold
import app.notekea.core.presentation.designsystem.components.settings.NotekeaSettingsPage
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.formatBytes
import app.notekea.core.presentation.settings.SettingsSpotlight
import app.notekea.core.settings.domain.SettingsPlace
import app.notekea.resources.Res
import app.notekea.resources.models_cancel
import app.notekea.resources.models_change_failed
import app.notekea.resources.models_checking
import app.notekea.resources.models_delete
import app.notekea.resources.models_delete_message
import app.notekea.resources.models_delete_title
import app.notekea.resources.models_fits
import app.notekea.resources.models_folder
import app.notekea.resources.models_intro
import app.notekea.resources.models_load_failed
import app.notekea.resources.models_other_sizes
import app.notekea.resources.models_powerful
import app.notekea.resources.settings_section_ai
import org.jetbrains.compose.resources.stringResource

private const val PREVIEW_HEIGHT_DP = 560
private const val PREVIEW_WIDTH_DP = 560

/**
 * Settings → AI model: what the chat model is, the size for this computer as a card
 * with its download, the other sizes folded under "Other sizes", and where the models are kept. It scrolls when the
 * dialog is too short for it.
 */
@Composable
fun ModelManagerContent(
    state: ModelManagerState,
    onIntent: (ModelManagerIntent) -> Unit,
    modifier: Modifier = Modifier,
    spotlight: SettingsSpotlight? = null
) {
    // Other sizes shown by the help unfold first, as a tab opens before its setting is shown.
    LaunchedEffect(spotlight) {
        val isOtherSizes = spotlight?.place == SettingsPlace.AI_MODEL_OTHER_SIZES
        val isFolded = !state.isOtherSizesShown
        if (isOtherSizes && isFolded) onIntent(ModelManagerIntent.OnOtherSizesToggle)
    }

    NotekeaSettingsPage(
        title = stringResource(resource = Res.string.settings_section_ai),
        modifier = modifier
    ) {
        when {
            state.isLoading -> {
                Checking()
            }

            state.hasLoadFailed -> {
                ErrorBanner(message = stringResource(resource = Res.string.models_load_failed))
            }

            else -> {
                val changeFailed = stringResource(resource = Res.string.models_change_failed)
                if (state.hasChangeFailed) ErrorBanner(message = changeFailed)
                Models(state = state, onIntent = onIntent, spotlight = spotlight)
            }
        }
    }

    state.pendingDelete?.let { DeleteDialog(size = it, state = state, onIntent = onIntent) }
}

@Composable
private fun Checking() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingS)
    ) {
        val label = stringResource(resource = Res.string.models_checking)
        NotekeaProgressIndicator(label = label)

        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun Models(
    state: ModelManagerState,
    onIntent: (ModelManagerIntent) -> Unit,
    spotlight: SettingsSpotlight?
) {
    val featured = state.models.firstOrNull { it.size == state.featured }

    // The models Notekea did not measure are offered apart, for computers that hold them (the developer, 2026-12-10).
    val (others, powerful) = state
        .models
        .filterNot { it == featured }
        .partition { it.isTested }

    Text(
        text = stringResource(resource = Res.string.models_intro),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface
    )

    state
        .models
        .firstOrNull { it.size == state.recommended }
        ?.let {
            Text(
                text = stringResource(
                    resource = Res.string.models_fits,
                    stringResource(resource = nameOf(size = it.size)),
                    state.memoryGb
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

    featured?.let {
        NotekeaSpotlight(
            shownAt = spotlight?.serialFor(place = SettingsPlace.AI_MODEL_SIZE)
        ) {
            ModelCard(
                row = it,
                state = state,
                isFeatured = true,
                onIntent = onIntent,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    NotekeaSpotlight(
        shownAt = spotlight?.serialFor(place = SettingsPlace.AI_MODEL_OTHER_SIZES)
    ) {
        ModelFold(
            title = stringResource(resource = Res.string.models_other_sizes),
            models = others,
            isOpen = state.isOtherSizesShown,
            onToggle = { onIntent(ModelManagerIntent.OnOtherSizesToggle) },
            state = state,
            onIntent = onIntent
        )
    }

    if (powerful.isNotEmpty()) {
        ModelFold(
            title = stringResource(resource = Res.string.models_powerful),
            models = powerful,
            isOpen = state.isPowerfulShown,
            onToggle = { onIntent(ModelManagerIntent.OnPowerfulToggle) },
            state = state,
            onIntent = onIntent
        )
    }

    NotekeaSpotlight(
        shownAt = spotlight?.serialFor(place = SettingsPlace.AI_MODEL_FOLDER)
    ) {
        Text(
            text = stringResource(resource = Res.string.models_folder, state.folder),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Models folded under a heading: the sizes not featured, or those for powerful computers; plain rows once open. */
@Composable
private fun ModelFold(
    title: String,
    models: List<ModelRow>,
    isOpen: Boolean,
    onToggle: () -> Unit,
    state: ModelManagerState,
    onIntent: (ModelManagerIntent) -> Unit
) {
    Column {
        NotekeaSectionHeader(
            title = title,
            isOpen = isOpen,
            onToggle = onToggle,
            count = models.size
        )

        NotekeaFold(isOpen = isOpen) {
            Column(
                modifier = Modifier.padding(top = NotekeaDimensions.SpacingS),
                verticalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingL)
            ) {
                models.forEach {
                    ModelCard(row = it, state = state, isFeatured = false, onIntent = onIntent)
                }
            }
        }
    }
}

@Composable
private fun DeleteDialog(
    size: ModelSize,
    state: ModelManagerState,
    onIntent: (ModelManagerIntent) -> Unit
) {
    val row = state.models.firstOrNull { it.size == size } ?: return

    NotekeaConfirmDialog(
        title = stringResource(
            resource = Res.string.models_delete_title,
            stringResource(resource = nameOf(size = size))
        ),
        message = stringResource(
            resource = Res.string.models_delete_message,
            formatBytes(bytes = state.freedBy(row = row))
        ),
        confirmLabel = stringResource(resource = Res.string.models_delete),
        cancelLabel = stringResource(resource = Res.string.models_cancel),
        buttonOrder = state.buttonOrder,
        onConfirm = { onIntent(ModelManagerIntent.OnDeleteConfirm) },
        onDismiss = { onIntent(ModelManagerIntent.OnDeleteDismiss) },
        isDestructive = true,
        isStacked = state.stacksAlertButtons
    )
}

@Preview
@Composable
private fun ModelManagerContentPreview() {
    NotekeaPreviewThemes {
        listOf(
            ModelManagerState(),
            ModelManagerState(isLoading = false, hasLoadFailed = true),
            ModelManagerSamples.notInstalled,
            ModelManagerSamples.downloading,
            ModelManagerSamples.inUse,
            ModelManagerSamples.inUse.copy(hasChangeFailed = true)
        ).forEach {
            ModelManagerContent(
                state = it,
                onIntent = {
                },
                modifier = Modifier.size(width = PREVIEW_WIDTH_DP.dp, height = PREVIEW_HEIGHT_DP.dp)
            )
        }
    }
}
