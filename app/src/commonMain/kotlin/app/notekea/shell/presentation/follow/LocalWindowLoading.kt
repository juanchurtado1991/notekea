package app.notekea.shell.presentation.follow

import androidx.compose.runtime.staticCompositionLocalOf

/** The window's [WindowLoading]: the vault writes it, the first-run welcome reads it. */
val LocalWindowLoading = staticCompositionLocalOf { WindowLoading() }
