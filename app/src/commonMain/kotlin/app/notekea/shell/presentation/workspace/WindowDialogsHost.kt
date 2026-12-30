package app.notekea.shell.presentation.workspace

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.platform.domain.settingsShortcut
import app.notekea.core.presentation.platform.WindowDialog
import app.notekea.core.presentation.platform.WindowDialogs
import app.notekea.core.presentation.platform.WindowShortcut
import app.notekea.core.presentation.settings.SettingsSpotlight
import app.notekea.settings.presentation.SettingsDialog
import app.notekea.settings.presentation.SettingsSection

@Composable
fun WindowDialogsHost(
    platformConventions: PlatformConventions,
    dialogs: WindowDialogs,
    aiModelSection: @Composable (Modifier, SettingsSpotlight?) -> Unit,
    syncSection: @Composable (Modifier, SettingsSpotlight?) -> Unit,
    vaultPath: String?
) {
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
