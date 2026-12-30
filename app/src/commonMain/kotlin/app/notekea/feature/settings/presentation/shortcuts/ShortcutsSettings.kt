package app.notekea.feature.settings.presentation.shortcuts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.notekea.core.designsystem.components.NotekeaKeycaps
import app.notekea.core.designsystem.components.feedback.NotekeaSpotlight
import app.notekea.core.designsystem.components.settings.NotekeaSettingsGroup
import app.notekea.core.designsystem.components.settings.NotekeaSettingsPage
import app.notekea.core.designsystem.components.settings.NotekeaSettingsRow
import app.notekea.core.designsystem.theme.NotekeaDimensions
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.settings.domain.SettingsPlace
import app.notekea.core.ui.settings.SettingsSpotlight
import app.notekea.core.ui.shortcuts.keys
import app.notekea.feature.settings.presentation.about.AboutShortcut
import app.notekea.feature.settings.presentation.about.AboutShortcuts
import app.notekea.resources.Res
import app.notekea.resources.settings_section_shortcuts
import app.notekea.resources.settings_shortcuts_hint
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ShortcutsSettings(
    platformConventions: PlatformConventions,
    spotlight: SettingsSpotlight?,
    modifier: Modifier = Modifier
) {
    val operatingSystem = platformConventions.operatingSystem

    NotekeaSettingsPage(stringResource(Res.string.settings_section_shortcuts), modifier) {
        NotekeaSpotlight(spotlight?.serialFor(SettingsPlace.SHORTCUTS_LIST)) {
            val hint = stringResource(Res.string.settings_shortcuts_hint)

            Column(verticalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingL)) {
                val groups = AboutShortcuts.groups(platformConventions)

                groups.forEachIndexed { index, group ->
                    val footnote = hint.takeIf { index == 0 }

                    NotekeaSettingsGroup(
                        group.shortcuts.map { shortcut ->
                            {
                                ShortcutRow(shortcut, shortcut.shortcut.keys(operatingSystem))
                            }
                        },
                        header = stringResource(group.title),
                        footnote = footnote
                    )
                }
            }
        }
    }
}

@Composable
private fun ShortcutRow(shortcut: AboutShortcut, keys: List<String>) {
    NotekeaSettingsRow(stringResource(shortcut.label)) {
        NotekeaKeycaps(keys)
    }
}
