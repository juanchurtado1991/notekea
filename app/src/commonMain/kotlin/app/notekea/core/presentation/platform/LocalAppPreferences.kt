package app.notekea.core.presentation.platform

import androidx.compose.runtime.staticCompositionLocalOf
import app.notekea.core.preferences.domain.AppPreferences

val LocalAppPreferences = staticCompositionLocalOf { AppPreferences() }
