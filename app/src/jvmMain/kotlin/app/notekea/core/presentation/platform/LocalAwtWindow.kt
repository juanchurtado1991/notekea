package app.notekea.core.presentation.platform

import androidx.compose.runtime.staticCompositionLocalOf
import java.awt.Window

val LocalAwtWindow = staticCompositionLocalOf<Window?> { null }
