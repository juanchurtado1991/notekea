package app.notekea.core.presentation.platform

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import com.sun.jna.Platform

private const val DARK_LUMINANCE = 0.5f
private const val PREVIEW_TEXT = "On Windows the title bar above takes this theme's light or dark"

/** On Windows, the system's title bar takes the theme's light or dark ([WindowsTitleBar]) as the theme changes. */
@Composable
internal fun WindowsTitleBarTheme() {
    val window = LocalAwtWindow.current ?: return
    if (!Platform.isWindows()) return
    val isDark = MaterialTheme.colorScheme.background.luminance() < DARK_LUMINANCE
    LaunchedEffect(window, isDark) { WindowsTitleBar.follow(window = window, isDark = isDark) }
}

@Preview
@Composable
private fun WindowsTitleBarThemePreview() {
    NotekeaPreviewThemes {
        WindowsTitleBarTheme()
        Text(text = PREVIEW_TEXT)
    }
}
