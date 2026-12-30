package app.notekea.core.ui.window

import androidx.compose.runtime.staticCompositionLocalOf
import java.awt.Window

val LocalAwtWindow = staticCompositionLocalOf<Window?> { null }
