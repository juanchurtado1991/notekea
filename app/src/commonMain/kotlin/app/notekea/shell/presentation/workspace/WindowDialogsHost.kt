package app.notekea.shell.presentation.workspace

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.platform.domain.settingsShortcut
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.presentation.platform.WindowDialog
import app.notekea.core.presentation.platform.WindowDialogs
import app.notekea.core.presentation.platform.WindowShortcut
import app.notekea.core.presentation.settings.SettingsSpotlight
import app.notekea.settings.presentation.SettingsDialog
import app.notekea.settings.presentation.SettingsSection

private const val PREVIEW_TEXT = "Settings opens over this"

/**
 * Settings over the window while [dialogs] says so, at the section asked for; [aiModelSection] and [syncSection] are its
 * AI model and Sync sections.
 */
@Composable
fun WindowDialogsHost(
    platformConventions: PlatformConventions,
    dialogs: WindowDialogs,
    aiModelSection: @Composable (Modifier, SettingsSpotlight?) -> Unit,
    syncSection: @Composable (Modifier, SettingsSpotlight?) -> Unit,
    vaultPath: String?
) {
    // Mod+, opens Settings from anywhere, the welcome screen too (5.2).
    WindowShortcut(platformConventions.settingsShortcut) {
        dialogs.show(WindowDialog.SETTINGS)
    }

    dialogs.shown?.let { dialog ->
        SettingsDialog(
            { dialogs.close() },
            platformConventions,
            vaultPath = vaultPath,
            aiModelSection = aiModelSection,
            syncSection = syncSection,
            initialSection = sectionOf(dialog),
            asked = dialogs.asked
        )
    }
}

private fun sectionOf(dialog: WindowDialog): SettingsSection = when (dialog) {
    WindowDialog.SETTINGS -> SettingsSection.GENERAL
    WindowDialog.AI_MODEL -> SettingsSection.AI_MODEL
    WindowDialog.SYNC -> SettingsSection.SYNC
    WindowDialog.PROPERTIES -> SettingsSection.PROPERTIES
    WindowDialog.SHORTCUTS -> SettingsSection.SHORTCUTS
    WindowDialog.ABOUT -> SettingsSection.ABOUT
}

@Preview
@Composable
private fun WindowDialogsHostPreview() {
    NotekeaPreviewThemes {
        Text(PREVIEW_TEXT)

        WindowDialogsHost(
            PreviewPlatformConventions.linux,
            WindowDialogs(),
            vaultPath = null,
            aiModelSection = { _, _ -> },
            syncSection = { _, _ -> }
        )
    }
}
