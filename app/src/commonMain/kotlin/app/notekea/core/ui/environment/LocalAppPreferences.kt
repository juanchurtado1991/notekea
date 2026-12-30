package app.notekea.core.ui.environment

import androidx.compose.runtime.staticCompositionLocalOf
import app.notekea.core.preferences.domain.AppPreferences

val LocalAppPreferences = staticCompositionLocalOf { AppPreferences() }
