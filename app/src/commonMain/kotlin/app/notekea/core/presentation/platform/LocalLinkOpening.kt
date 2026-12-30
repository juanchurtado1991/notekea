package app.notekea.core.presentation.platform

import androidx.compose.runtime.staticCompositionLocalOf

/** Every link goes through it: Compose's own handler, restored by each dialog, fails the window on a bad address. */
val LocalLinkOpening = staticCompositionLocalOf<(String) -> Unit> { {} }
