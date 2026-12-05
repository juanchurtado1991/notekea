package app.notekea.core.presentation.platform

import androidx.compose.runtime.staticCompositionLocalOf
import java.awt.Window

/** The AWT window this content is drawn in; null outside the app's own window (a test, Notekea QA's runner). */
val LocalAwtWindow = staticCompositionLocalOf<Window?> { null }
