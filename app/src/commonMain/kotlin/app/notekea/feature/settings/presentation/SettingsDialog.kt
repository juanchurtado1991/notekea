package app.notekea.feature.settings.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.designsystem.components.NotekeaCloseButton
import app.notekea.core.designsystem.components.NotekeaDialog
import app.notekea.core.designsystem.components.settings.NotekeaSettingsPageCorner
import app.notekea.core.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.ui.settings.SettingsSpotlight
import app.notekea.feature.settings.presentation.about.AboutSettings
import app.notekea.feature.settings.presentation.about.update.AboutUpdates
import app.notekea.feature.settings.presentation.appearance.AppearanceSettings
import app.notekea.feature.settings.presentation.files.FilesSettings
import app.notekea.feature.settings.presentation.help.SettingsHelpBar
import app.notekea.feature.settings.presentation.help.SettingsHelpIntent
import app.notekea.feature.settings.presentation.memory.MemorySettings
import app.notekea.feature.settings.presentation.preferences.EditorSettings
import app.notekea.feature.settings.presentation.preferences.GeneralSettings
import app.notekea.feature.settings.presentation.properties.PropertySettings
import app.notekea.feature.settings.presentation.shortcuts.ShortcutsSettings
import app.notekea.feature.settings.presentation.suggestions.SuggestionSettings
import app.notekea.resources.Res
import app.notekea.resources.settings_close
import org.jetbrains.compose.resources.stringResource

private const val DIALOG_HEIGHT_DP = 580
private const val DIALOG_WIDTH_DP = 780

private const val HELP_WIDTH_DP = 340

@Composable
fun SettingsDialog(
    onDismiss: () -> Unit,
    platformConventions: PlatformConventions,
    aiModelSection: @Composable (Modifier, SettingsSpotlight?) -> Unit,
    syncSection: @Composable (Modifier, SettingsSpotlight?) -> Unit,
    vaultPath: String?,
    initialSection: SettingsSection = SettingsSection.GENERAL,
    viewModels: SettingsViewModels = SettingsViewModels.fromKoin(vaultPath),
    asked: Int = 0
) {
    val help by viewModels.help.state.collectAsState()

    var section by remember(initialSection, asked) { mutableStateOf(initialSection) }
    val spotlight = help.spotlight

    DisposableEffect(viewModels.help) {
        onDispose { viewModels.help.onIntent(SettingsHelpIntent.OnClose) }
    }

    LaunchedEffect(spotlight) {
        spotlight?.let { section = SettingsSection.of(it.place.topic) }
    }

    NotekeaDialog(
        onDismiss,
        Modifier.size(DIALOG_WIDTH_DP.dp, DIALOG_HEIGHT_DP.dp),
        {
            SettingsHelpBar(
                help,
                section == SettingsSection.SYNC,
                {
                    viewModels.help.onIntent(SettingsHelpIntent.OnDraftChange(it))
                },
                {
                    viewModels.help.onIntent(SettingsHelpIntent.OnAsk(section.topic))
                },
                { viewModels.help.onIntent(SettingsHelpIntent.OnStop) },
                { viewModels.help.onIntent(SettingsHelpIntent.OnShow(it)) },
                Modifier.fillMaxSize()
            )
        },
        HELP_WIDTH_DP.dp
    ) {
        Row {
            SettingsSidebar(section, { section = it })

            Box(Modifier.weight(1f).fillMaxHeight()) {
                SectionContent(
                    section,
                    viewModels,
                    platformConventions,
                    spotlight = spotlight,
                    aiModelSection = aiModelSection,
                    syncSection = syncSection
                )

                val corner = Modifier
                    .align(alignment = Alignment.TopEnd)
                    .padding(NotekeaSettingsPageCorner)

                Box(corner) {
                    NotekeaCloseButton(stringResource(Res.string.settings_close), onDismiss)
                }
            }
        }
    }
}

@Composable
private fun SectionContent(
    section: SettingsSection,
    viewModels: SettingsViewModels,
    platformConventions: PlatformConventions,
    aiModelSection: @Composable (Modifier, SettingsSpotlight?) -> Unit,
    syncSection: @Composable (Modifier, SettingsSpotlight?) -> Unit,
    spotlight: SettingsSpotlight?
) {
    val fill = Modifier.fillMaxSize()

    when (section) {
        SettingsSection.GENERAL -> {
            val preferences by viewModels.preferences.state.collectAsState()
            GeneralSettings(preferences, viewModels.preferences::onIntent, spotlight, fill)
        }

        SettingsSection.APPEARANCE -> {
            val appearance by viewModels.appearance.state.collectAsState()
            AppearanceSettings(appearance, viewModels.appearance::onIntent, fill, spotlight)
        }

        SettingsSection.EDITOR -> {
            val preferences by viewModels.preferences.state.collectAsState()
            EditorSettings(preferences, viewModels.preferences::onIntent, spotlight, fill)
        }

        SettingsSection.PROPERTIES -> {
            val properties by viewModels.properties.state.collectAsState()
            PropertySettings(properties, viewModels.properties::onIntent, spotlight, fill)
        }

        SettingsSection.FILES -> {
            val files by viewModels.files.state.collectAsState()
            FilesSettings(files, viewModels.files::onIntent, spotlight, fill)
        }

        SettingsSection.AI_MODEL -> {
            aiModelSection(fill, spotlight)
        }

        SettingsSection.CHAT_MEMORY -> {
            val memory by viewModels.memory.state.collectAsState()
            MemorySettings(memory, viewModels.memory::onIntent, spotlight, fill)
        }

        SettingsSection.SUGGESTIONS -> {
            val suggestions by viewModels.suggestions.state.collectAsState()
            SuggestionSettings(suggestions, viewModels.suggestions::onIntent, fill)
        }

        SettingsSection.SYNC -> {
            syncSection(fill, spotlight)
        }

        SettingsSection.SHORTCUTS -> {
            ShortcutsSettings(platformConventions, spotlight, fill)
        }

        SettingsSection.ABOUT -> {
            val about by viewModels.about.state.collectAsState()
            val update by viewModels.update.state.collectAsState()

            AboutSettings(about, viewModels.about::onIntent, spotlight, fill) {
                AboutUpdates(update, viewModels.update::onIntent)
            }
        }
    }
}

@Preview
@Composable
private fun SettingsDialogPreview() {
    NotekeaPreviewThemes {
        SettingsSidebar(SettingsSection.GENERAL, {})
    }
}
