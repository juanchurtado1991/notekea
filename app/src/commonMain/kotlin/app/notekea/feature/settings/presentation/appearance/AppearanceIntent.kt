package app.notekea.feature.settings.presentation.appearance

import app.notekea.core.appearance.domain.ColorTheme
import app.notekea.core.appearance.domain.ThemeMode
import kotlinx.coroutines.CompletableDeferred

sealed interface AppearanceIntent {
    data class OnThemeChoose(val theme: ColorTheme) : AppearanceIntent

    data class OnModeChoose(val mode: ThemeMode) : AppearanceIntent

    data object OnReduceMotionToggle : AppearanceIntent

    data object OnSystemAccentToggle : AppearanceIntent

    data class OnFlushRequest(val done: CompletableDeferred<Unit>) : AppearanceIntent
}
