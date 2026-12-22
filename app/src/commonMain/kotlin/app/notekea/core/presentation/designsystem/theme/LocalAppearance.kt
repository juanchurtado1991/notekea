package app.notekea.core.presentation.designsystem.theme

import androidx.compose.runtime.staticCompositionLocalOf
import app.notekea.core.appearance.domain.Appearance

/**
 * The color theme and mode chosen in Settings, provided around the app's windows so every [NotekeaTheme] follows a
 * change at once.
 */
val LocalAppearance = staticCompositionLocalOf { Appearance() }
