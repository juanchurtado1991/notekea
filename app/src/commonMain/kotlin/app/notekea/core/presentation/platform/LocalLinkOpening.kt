package app.notekea.core.presentation.platform

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Opens an address outside Notekea, saying so when it cannot be ([LinkOpening]). Every link goes through it and none
 * through Compose's own handler, which each dialog and menu puts back and which fails the window on a bad address.
 * Nothing opens by default, so previews and tests need no browser.
 */
val LocalLinkOpening = staticCompositionLocalOf<(String) -> Unit> { {} }
