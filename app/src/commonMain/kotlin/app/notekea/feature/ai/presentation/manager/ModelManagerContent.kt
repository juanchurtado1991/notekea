package app.notekea.feature.ai.presentation.manager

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
import app.notekea.core.designsystem.components.NotekeaCard
import app.notekea.core.designsystem.components.NotekeaConfirmDialog
import app.notekea.core.designsystem.components.NotekeaMutedText
import app.notekea.core.designsystem.components.NotekeaSectionHeader
import app.notekea.core.designsystem.components.feedback.ErrorBanner
import app.notekea.core.designsystem.components.feedback.NotekeaProgressIndicator
import app.notekea.core.designsystem.components.feedback.NotekeaSpotlight
import app.notekea.core.designsystem.components.layout.NotekeaFold
import app.notekea.core.designsystem.components.settings.NotekeaSettingsPage
import app.notekea.core.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.designsystem.theme.NotekeaDimensions
import app.notekea.core.llm.domain.ModelSize
import app.notekea.core.settings.domain.SettingsPlace
import app.notekea.core.ui.llm.nameResource
import app.notekea.core.ui.settings.SettingsSpotlight
import app.notekea.core.ui.text.formatBytes
import app.notekea.resources.Res
import app.notekea.resources.download_cancel
import app.notekea.resources.models_change_failed
import app.notekea.resources.models_checking
import app.notekea.resources.models_delete
import app.notekea.resources.models_delete_message
import app.notekea.resources.models_delete_title
import app.notekea.resources.models_fits
import app.notekea.resources.models_folder
import app.notekea.resources.models_intro
import app.notekea.resources.models_load_failed
import app.notekea.resources.models_none_fit
import app.notekea.resources.models_other_sizes
import app.notekea.resources.models_powerful
import app.notekea.resources.settings_section_ai
import org.jetbrains.compose.resources.stringResource

private const val PREVIEW_HEIGHT_DP = 560
private const val PREVIEW_WIDTH_DP = 560

@Composable
fun ModelManagerContent(
    state: ModelManagerState,
    onIntent: (ModelManagerIntent) -> Unit,
    modifier: Modifier = Modifier,
    spotlight: SettingsSpotlight? = null
) {
    LaunchedEffect(spotlight) {
        val isOtherSizes = spotlight?.place == SettingsPlace.AI_MODEL_OTHER_SIZES
        val isFolded = !state.isOtherSizesShown
        if (isOtherSizes && isFolded) onIntent(ModelManagerIntent.OnOtherSizesToggle)
    }

    NotekeaSettingsPage(stringResource(Res.string.settings_section_ai), modifier) {
        when {
            state.isLoading -> {
                Checking()
            }

            state.hasLoadFailed -> {
                ErrorBanner(stringResource(Res.string.models_load_failed))
            }

            else -> {
                val changeFailed = stringResource(Res.string.models_change_failed)
                if (state.hasChangeFailed) ErrorBanner(changeFailed)
                Models(state, onIntent, spotlight)
            }
        }
    }

    state.pendingDelete?.let { DeleteDialog(it, state, onIntent) }
}

@Composable
private fun Checking() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingS)
    ) {
        val label = stringResource(Res.string.models_checking)
        NotekeaProgressIndicator(label)

        NotekeaMutedText(label, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun Models(
    state: ModelManagerState,
    onIntent: (ModelManagerIntent) -> Unit,
    spotlight: SettingsSpotlight?
) {
    val featured = state.rowOf(state.featured)

    val (others, powerful) = state
        .models
        .filterNot { it == featured }
        .partition { it.isTested }

    Text(
        stringResource(Res.string.models_intro),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface
    )

    state
        .rowOf(state.recommended)
        ?.let {
            NotekeaMutedText(
                stringResource(
                    resource = Res.string.models_fits,
                    stringResource(it.size.nameResource),
                    state.memoryGb
                ),
                style = MaterialTheme.typography.bodyMedium
            )
        }

    NotekeaSpotlight(spotlight?.serialFor(SettingsPlace.AI_MODEL_SIZE)) {
        Column(verticalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingL)) {
            if (!state.isAnyFitting) NoneFits(state)

            featured?.let {
                ModelCard(
                    it,
                    state,
                    true,
                    onIntent,
                    Modifier.fillMaxWidth()
                )
            }
        }
    }

    NotekeaSpotlight(spotlight?.serialFor(SettingsPlace.AI_MODEL_OTHER_SIZES)) {
        ModelFold(
            stringResource(Res.string.models_other_sizes),
            others,
            state.isOtherSizesShown,
            { onIntent(ModelManagerIntent.OnOtherSizesToggle) },
            state,
            onIntent
        )
    }

    if (powerful.isNotEmpty()) {
        ModelFold(
            stringResource(Res.string.models_powerful),
            powerful,
            state.isPowerfulShown,
            { onIntent(ModelManagerIntent.OnPowerfulToggle) },
            state,
            onIntent
        )
    }

    NotekeaSpotlight(spotlight?.serialFor(SettingsPlace.AI_MODEL_FOLDER)) {
        NotekeaMutedText(stringResource(resource = Res.string.models_folder, state.folder))
    }
}

@Composable
private fun NoneFits(state: ModelManagerState) {
    NotekeaCard(Modifier.fillMaxWidth()) {
        Text(
            stringResource(
                Res.string.models_none_fit,
                state.leastMemoryGb,
                state.memoryGb
            ),
            Modifier.padding(NotekeaDimensions.SpacingM),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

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
            title,
            isOpen = isOpen,
            onToggle = onToggle,
            count = models.size
        )

        NotekeaFold(isOpen) {
            Column(
                Modifier.padding(top = NotekeaDimensions.SpacingS),
                Arrangement.spacedBy(NotekeaDimensions.SpacingL)
            ) {
                models.forEach {
                    ModelCard(it, state, false, onIntent)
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
    val row = state.rowOf(size) ?: return

    NotekeaConfirmDialog(
        stringResource(resource = Res.string.models_delete_title, stringResource(size.nameResource)),
        stringResource(resource = Res.string.models_delete_message, formatBytes(state.freedBy(row))),
        stringResource(Res.string.models_delete),
        stringResource(Res.string.download_cancel),
        { onIntent(ModelManagerIntent.OnDeleteConfirm) },
        { onIntent(ModelManagerIntent.OnDeleteDismiss) },
        isDestructive = true
    )
}

@Preview
@Composable
private fun ModelManagerContentPreview() {
    NotekeaPreviewThemes {
        listOf(
            ModelManagerState(),
            ModelManagerState(false, true),
            ModelManagerSamples.notInstalled,
            ModelManagerSamples.noneFits,
            ModelManagerSamples.downloading,
            ModelManagerSamples.inUse,
            ModelManagerSamples.inUse.copy(hasChangeFailed = true)
        ).forEach {
            ModelManagerContent(
                it,
                {
                },
                Modifier.size(PREVIEW_WIDTH_DP.dp, PREVIEW_HEIGHT_DP.dp)
            )
        }
    }
}
