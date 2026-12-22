package app.notekea.settings.presentation.files

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.presentation.designsystem.components.feedback.ErrorBanner
import app.notekea.core.presentation.designsystem.components.feedback.NotekeaSpotlight
import app.notekea.core.presentation.designsystem.components.menus.NotekeaMenuItem
import app.notekea.core.presentation.designsystem.components.menus.NotekeaPopUpButton
import app.notekea.core.presentation.designsystem.components.menus.folderMenuOf
import app.notekea.core.presentation.designsystem.components.settings.NotekeaSettingsChoiceRow
import app.notekea.core.presentation.designsystem.components.settings.NotekeaSettingsGroup
import app.notekea.core.presentation.designsystem.components.settings.NotekeaSettingsPage
import app.notekea.core.presentation.designsystem.components.settings.NotekeaSettingsRow
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.settings.SettingsSpotlight
import app.notekea.core.settings.domain.SettingsPlace
import app.notekea.resources.Res
import app.notekea.resources.settings_attachments_folder
import app.notekea.resources.settings_daily_notes_folder
import app.notekea.resources.settings_daily_notes_format
import app.notekea.resources.settings_files_failed
import app.notekea.resources.settings_files_hint
import app.notekea.resources.settings_files_no_vault
import app.notekea.resources.settings_folder_root
import app.notekea.resources.settings_folders_group
import app.notekea.resources.settings_section_files
import app.notekea.resources.settings_templates_folder
import org.jetbrains.compose.resources.stringResource

/**
 * Settings → Files (5.2): where the open vault's attachments, daily notes and templates go, and the daily note's date
 * format, as Obsidian's settings of the vault say; without a vault it says to open one.
 */
@Composable
internal fun FilesSettings(
    state: FilesSettingsState,
    onIntent: (FilesSettingsIntent) -> Unit,
    spotlight: SettingsSpotlight?,
    modifier: Modifier = Modifier
) {
    // Read again each time the page shows: Obsidian may have changed these since, and a save writes them whole.
    LaunchedEffect(Unit) { onIntent(FilesSettingsIntent.OnShown) }

    NotekeaSettingsPage(
        stringResource(Res.string.settings_section_files),
        modifier
    ) {
        if (!state.hasVault) {
            Text(
                stringResource(Res.string.settings_files_no_vault),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            return@NotekeaSettingsPage
        }

        if (state.hasFailed) {
            ErrorBanner(stringResource(Res.string.settings_files_failed))
        }

        NotekeaSettingsGroup(
            header = stringResource(Res.string.settings_folders_group),
            rows = listOf(
                {
                    FolderChoice(
                        stringResource(Res.string.settings_attachments_folder),
                        state.attachments,
                        state.foldersWith(state.attachments),
                        spotlight?.serialFor(SettingsPlace.FILES_ATTACHMENTS)
                    ) { onIntent(FilesSettingsIntent.OnAttachmentsChange(it)) }
                },
                {
                    FolderChoice(
                        stringResource(Res.string.settings_daily_notes_folder),
                        state.dailyFolder,
                        state.foldersWith(state.dailyFolder),
                        spotlight?.serialFor(SettingsPlace.FILES_DAILY_FOLDER)
                    ) { onIntent(FilesSettingsIntent.OnDailyFolderChange(it)) }
                },
                {
                    FormatChoice(
                        state,
                        spotlight?.serialFor(SettingsPlace.FILES_DAILY_FORMAT)
                    ) { onIntent(FilesSettingsIntent.OnDailyFormatChange(it)) }
                },
                {
                    FolderChoice(
                        stringResource(Res.string.settings_templates_folder),
                        state.templatesFolder,
                        state.foldersWith(state.templatesFolder),
                        spotlight?.serialFor(SettingsPlace.FILES_TEMPLATES)
                    ) { onIntent(FilesSettingsIntent.OnTemplatesFolderChange(it)) }
                }
            ),
            footnote = stringResource(Res.string.settings_files_hint)
        )
    }
}

// A folder chosen among the vault's own, the vault's top folder first: nothing to type, nothing to misspell.
@Composable
private fun FolderChoice(
    label: String,
    folder: String,
    folders: List<String>,
    shownAt: Int?,
    onChoose: (String) -> Unit
) {
    val root = stringResource(Res.string.settings_folder_root)

    val choices = folderMenuOf(folder = folder, folders = folders, root = root, onChoose = onChoose)

    NotekeaSettingsChoiceRow(
        label,
        folder.ifEmpty { root },
        choices,
        spotlitAt = shownAt
    )
}

// The daily note's name as today is written in each format ("13-11-2026"), not as the format's letters.
@Composable
private fun FormatChoice(state: FilesSettingsState, shownAt: Int?, onChoose: (String) -> Unit) {
    val label = stringResource(Res.string.settings_daily_notes_format)
    val current = state.dailyFormat.ifBlank { DateFormatChoice.FORMATS.first() }

    val choices = state.formats.map { choice ->
        NotekeaMenuItem(
            choice.example,
            { onChoose(choice.format) },
            isChecked = choice.format == current
        )
    }

    val shown = state.formats.firstOrNull { it.format == current }?.example
        ?: current

    NotekeaSettingsChoiceRow(label, shown, choices, spotlitAt = shownAt)
}

@Preview
@Composable
private fun FilesSettingsPreview() {
    NotekeaPreviewThemes {
        FilesSettings(
            FilesSettingsState(
                true,
                "attachments",
                "journal/daily",
                folders = listOf("attachments", "journal", "journal/daily", "templates"),
                formats = listOf(
                    DateFormatChoice("YYYY-MM-DD", "2026-11-13")
                )
            ),
            {},
            null
        )
    }
}
