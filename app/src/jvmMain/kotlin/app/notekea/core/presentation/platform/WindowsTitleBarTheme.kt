package app.notekea.core.presentation.platform

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import app.notekea.core.presentation.designsystem.theme.isDark
import com.sun.jna.Platform

@Composable
internal fun WindowsTitleBarTheme() {
    val window = LocalAwtWindow.current ?: return
    if (!Platform.isWindows()) return
    val isDark = MaterialTheme.colorScheme.isDark
    LaunchedEffect(window, isDark) { WindowsTitleBar.follow(window, isDark) }
}
