package app.notekea.feature.settings.presentation.preferences

import app.notekea.core.preferences.domain.AppLanguage
import app.notekea.core.preferences.domain.LineWidth
import app.notekea.core.preferences.domain.WebUpdateEvery

sealed interface PreferencesIntent {
    data class OnLanguageChoose(val language: AppLanguage) : PreferencesIntent

    data object OnOpenLastVaultToggle : PreferencesIntent

    data object OnShowWelcomeAgain : PreferencesIntent

    data class OnWebUpdateChoose(val every: WebUpdateEvery) : PreferencesIntent

    data class OnTextSizeChoose(val size: Int) : PreferencesIntent

    data class OnLineWidthChoose(val width: LineWidth) : PreferencesIntent
}
