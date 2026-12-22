package app.notekea.core.presentation.designsystem.theme

import androidx.compose.runtime.staticCompositionLocalOf

/** The system's dark theme setting; null when unknown, and [NotekeaTheme] then asks Compose. */
val LocalSystemDarkTheme = staticCompositionLocalOf<Boolean?> { null }
