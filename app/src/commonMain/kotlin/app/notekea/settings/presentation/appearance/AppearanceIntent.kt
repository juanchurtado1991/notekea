package app.notekea.settings.presentation.appearance

import app.notekea.core.appearance.domain.ColorTheme
import app.notekea.core.appearance.domain.ThemeMode

sealed interface AppearanceIntent {
    /** A theme's card, clicked or with Enter. */
    data class OnThemeChoose(val theme: ColorTheme) : AppearanceIntent

    /** System, Light or Dark. */
    data class OnModeChoose(val mode: ThemeMode) : AppearanceIntent

    data object OnReduceMotionToggle : AppearanceIntent

    data object OnSystemAccentToggle : AppearanceIntent
}
