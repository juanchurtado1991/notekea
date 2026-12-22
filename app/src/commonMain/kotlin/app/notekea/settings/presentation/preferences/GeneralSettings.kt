package app.notekea.settings.presentation.preferences

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.preferences.domain.AppLanguage
import app.notekea.core.preferences.domain.AppPreferences
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.components.NotekeaButtonStyle
import app.notekea.core.presentation.designsystem.components.feedback.NotekeaSpotlight
import app.notekea.core.presentation.designsystem.components.fields.NotekeaSwitch
import app.notekea.core.presentation.designsystem.components.menus.NotekeaMenuItem
import app.notekea.core.presentation.designsystem.components.menus.NotekeaPopUpButton
import app.notekea.core.presentation.designsystem.components.settings.NotekeaSettingsChoiceRow
import app.notekea.core.presentation.designsystem.components.settings.NotekeaSettingsGroup
import app.notekea.core.presentation.designsystem.components.settings.NotekeaSettingsPage
import app.notekea.core.presentation.designsystem.components.settings.NotekeaSettingsRow
import app.notekea.core.presentation.designsystem.components.settings.NotekeaSettingsSwitchRow
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.settings.SettingsSpotlight
import app.notekea.core.settings.domain.SettingsPlace
import app.notekea.resources.Res
import app.notekea.resources.settings_language
import app.notekea.resources.settings_language_english
import app.notekea.resources.settings_language_group
import app.notekea.resources.settings_language_hint
import app.notekea.resources.settings_language_spanish
import app.notekea.resources.settings_language_system
import app.notekea.resources.settings_open_last_vault
import app.notekea.resources.settings_open_last_vault_hint
import app.notekea.resources.settings_section_general
import app.notekea.resources.settings_show_welcome
import app.notekea.resources.settings_show_welcome_button
import app.notekea.resources.settings_show_welcome_hint
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Settings → General: the language, the last vault at startup and the welcome shown again (5.2). */
@Composable
internal fun GeneralSettings(
    preferences: AppPreferences,
    onIntent: (PreferencesIntent) -> Unit,
    spotlight: SettingsSpotlight?,
    modifier: Modifier = Modifier
) {
    NotekeaSettingsPage(
        stringResource(Res.string.settings_section_general),
        modifier
    ) {
        WebUpdateSetting(preferences, onIntent)

        NotekeaSettingsGroup(
            header = stringResource(Res.string.settings_language_group),
            rows = listOf(
                { Language(preferences, onIntent, spotlight) },
                {
                    OpenLastVault(
                        preferences,
                        onIntent,
                        spotlight
                    )
                }
            ),
            footnote = stringResource(Res.string.settings_language_hint)
        )

        NotekeaSettingsGroup(
            listOf({ ShowWelcome(onIntent, spotlight) }),
            footnote = stringResource(Res.string.settings_show_welcome_hint)
        )
    }
}

@Composable
private fun Language(
    preferences: AppPreferences,
    onIntent: (PreferencesIntent) -> Unit,
    spotlight: SettingsSpotlight?
) {
    val label = stringResource(Res.string.settings_language)

    NotekeaSettingsChoiceRow(
        label,
        stringResource(nameOf(preferences.language)),
        AppLanguage.entries.map {
            NotekeaMenuItem(
                stringResource(nameOf(it)),
                { onIntent(PreferencesIntent.OnLanguageChoose(it)) },
                isChecked = it == preferences.language
            )
        },
        spotlitAt = spotlight?.serialFor(SettingsPlace.GENERAL_LANGUAGE)
    )
}

@Composable
private fun OpenLastVault(
    preferences: AppPreferences,
    onIntent: (PreferencesIntent) -> Unit,
    spotlight: SettingsSpotlight?
) {
    val label = stringResource(Res.string.settings_open_last_vault)

    NotekeaSettingsSwitchRow(
        label,
        preferences.opensLastVault,
        { onIntent(PreferencesIntent.OnOpenLastVaultToggle) },
        detail = stringResource(Res.string.settings_open_last_vault_hint),
        spotlitAt = spotlight?.serialFor(SettingsPlace.GENERAL_OPEN_LAST_VAULT)
    )
}

@Composable
private fun ShowWelcome(onIntent: (PreferencesIntent) -> Unit, spotlight: SettingsSpotlight?) {
    NotekeaSpotlight(
        spotlight?.serialFor(SettingsPlace.GENERAL_SHOW_WELCOME)
    ) {
        NotekeaSettingsRow(stringResource(Res.string.settings_show_welcome)) {
            NotekeaButton(
                stringResource(Res.string.settings_show_welcome_button),
                { onIntent(PreferencesIntent.OnShowWelcomeAgain) },
                style = NotekeaButtonStyle.SECONDARY
            )
        }
    }
}

private fun nameOf(language: AppLanguage): StringResource = when (language) {
    AppLanguage.SYSTEM -> Res.string.settings_language_system
    AppLanguage.ENGLISH -> Res.string.settings_language_english
    AppLanguage.SPANISH -> Res.string.settings_language_spanish
}

@Preview
@Composable
private fun GeneralSettingsPreview() {
    NotekeaPreviewThemes {
        GeneralSettings(AppPreferences(), {}, null)
    }
}
