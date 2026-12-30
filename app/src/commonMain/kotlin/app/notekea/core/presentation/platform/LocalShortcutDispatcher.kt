package app.notekea.core.presentation.platform

import androidx.compose.runtime.staticCompositionLocalOf

val LocalShortcutDispatcher = staticCompositionLocalOf { ShortcutDispatcher() }
