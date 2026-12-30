package app.notekea.core.presentation.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import app.notekea.core.appearance.domain.ColorTheme
import app.notekea.core.appearance.domain.ThemeMode

val LocalNotekeaCodeTextStyle = staticCompositionLocalOf { TextStyle.Default }

@Composable
fun NotekeaTheme(
    darkTheme: Boolean = isDark(LocalAppearance.current.mode),
    theme: ColorTheme = LocalAppearance.current.theme,
    content: @Composable () -> Unit
) {
    val shapes = Shapes(
        RoundedCornerShape(NotekeaDimensions.ControlRadius),
        RoundedCornerShape(NotekeaDimensions.ControlRadius),
        RoundedCornerShape(NotekeaDimensions.CardRadius),
        RoundedCornerShape(NotekeaDimensions.CardRadius)
    )

    val themeScheme = ColorThemeSchemes.of(theme, darkTheme)

    // The system accent replaces the theme's only when Appearance asks for it and the system has one.
    val accent = LocalSystemAccent.current.takeIf { LocalAppearance.current.usesSystemAccent }

    val colorScheme = remember(themeScheme, accent, darkTheme) {
        accent?.let { themeScheme.withAccent(it, darkTheme) } ?: themeScheme
    }

    MaterialTheme(colorScheme, typography = notekeaTypography(), shapes = shapes) {
        CompositionLocalProvider(
            // Text without a style is interface text (13); note text names bodyLarge.
            LocalTextStyle provides MaterialTheme.typography.bodyMedium,
            LocalNotekeaCodeTextStyle provides notekeaCodeTextStyle(),
            LocalReduceMotion provides
                (LocalAppearance.current.reduceMotion || LocalSystemReduceMotion.current)
        ) { content() }
    }
}

@Composable
private fun isDark(mode: ThemeMode): Boolean = when (mode) {
    ThemeMode.SYSTEM -> LocalSystemDarkTheme.current ?: isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}
