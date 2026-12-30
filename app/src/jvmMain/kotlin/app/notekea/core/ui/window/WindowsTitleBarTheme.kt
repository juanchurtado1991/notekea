package app.notekea.core.ui.window

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import app.notekea.core.designsystem.theme.isDark
import com.sun.jna.Platform

@Composable
internal fun WindowsTitleBarTheme() {
    val window = LocalAwtWindow.current ?: return
    if (!Platform.isWindows()) return
    val isDark = MaterialTheme.colorScheme.isDark
    LaunchedEffect(window, isDark) { WindowsTitleBar.follow(window, isDark) }
}
