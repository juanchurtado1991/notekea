package app.notekea.core.presentation.platform

import androidx.compose.runtime.staticCompositionLocalOf
import app.notekea.core.preferences.domain.AppPreferences

/** The app's preferences, for the screens that follow them. */
val LocalAppPreferences = staticCompositionLocalOf { AppPreferences() }
