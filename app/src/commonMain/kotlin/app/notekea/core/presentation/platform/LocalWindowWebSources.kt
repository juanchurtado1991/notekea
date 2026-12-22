package app.notekea.core.presentation.platform

import androidx.compose.runtime.staticCompositionLocalOf

/** The window's [WindowWebSources]: the vault writes it, Settings reads it. */
val LocalWindowWebSources = staticCompositionLocalOf { WindowWebSources() }
