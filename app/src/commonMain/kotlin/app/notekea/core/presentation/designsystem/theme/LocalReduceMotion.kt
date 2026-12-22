package app.notekea.core.presentation.designsystem.theme

import androidx.compose.runtime.staticCompositionLocalOf

/** Whether the system asks for less motion; false when it cannot tell. */
val LocalSystemReduceMotion = staticCompositionLocalOf { false }

/** Whether motion is reduced, by the app's setting or the system's; set by [NotekeaTheme]. */
val LocalReduceMotion = staticCompositionLocalOf { false }
