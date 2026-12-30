package app.notekea.feature.settings.presentation.about

import androidx.compose.runtime.Composable
import app.notekea.core.designsystem.components.NotekeaButton
import app.notekea.core.designsystem.components.NotekeaButtonStyle
import app.notekea.core.designsystem.components.settings.NotekeaSettingsGroup
import app.notekea.core.designsystem.components.settings.NotekeaSettingsRow
import app.notekea.core.designsystem.platform.LocalLinkOpening
import app.notekea.resources.Res
import app.notekea.resources.about_github
import app.notekea.resources.about_licenses_failed
import app.notekea.resources.about_licenses_open
import app.notekea.resources.about_privacy_open
import app.notekea.resources.settings_about_licenses
import app.notekea.resources.settings_about_licenses_text
import app.notekea.resources.settings_about_privacy
import app.notekea.resources.settings_about_privacy_group
import app.notekea.resources.settings_about_privacy_text
import app.notekea.resources.settings_about_source
import org.jetbrains.compose.resources.stringResource

private const val REPOSITORY_URL = "https://github.com/juanchurtado1991/notekea"
private const val PRIVACY_URL = "$REPOSITORY_URL/blob/main/PRIVACY.md"

@Composable
internal fun PrivacyAndLicenses(state: AboutState, onIntent: (AboutIntent) -> Unit) {
    val openLink = LocalLinkOpening.current
    val openLicenses = if (state.hasLicensesFailed) Res.string.about_licenses_failed else Res.string.about_licenses_open

    NotekeaSettingsGroup(
        header = stringResource(Res.string.settings_about_privacy_group),
        rows = listOf(
            {
                AboutRow(
                    stringResource(Res.string.settings_about_privacy),
                    stringResource(Res.string.about_privacy_open),
                    stringResource(Res.string.settings_about_privacy_text)
                ) { openLink(PRIVACY_URL) }
            },
            {
                AboutRow(
                    stringResource(Res.string.settings_about_licenses),
                    stringResource(openLicenses),
                    stringResource(Res.string.settings_about_licenses_text)
                ) { onIntent(AboutIntent.OnOpenLicenses) }
            },
            {
                AboutRow(
                    stringResource(Res.string.settings_about_source),
                    stringResource(Res.string.about_github),
                    null
                ) { openLink(REPOSITORY_URL) }
            }
        )
    )
}

@Composable
private fun AboutRow(
    title: String,
    button: String,
    detail: String?,
    onClick: () -> Unit
) = NotekeaSettingsRow(title, detail = detail) {
    NotekeaButton(button, onClick, style = NotekeaButtonStyle.SECONDARY)
}
