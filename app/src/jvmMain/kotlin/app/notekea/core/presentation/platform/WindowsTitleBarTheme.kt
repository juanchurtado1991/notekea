package app.notekea.core.presentation.platform

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import app.notekea.core.presentation.designsystem.theme.isDark
import com.sun.jna.Platform

/** On Windows, the system's title bar takes the theme's light or dark ([WindowsTitleBar]) as the theme changes. */
@Composable
internal fun WindowsTitleBarTheme() {
    val window = LocalAwtWindow.current ?: return
    if (!Platform.isWindows()) return
    val isDark = MaterialTheme.colorScheme.isDark
    LaunchedEffect(window, isDark) { WindowsTitleBar.follow(window, isDark) }
}
