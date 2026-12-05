package app.notekea.core.presentation.platform

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Asks the vault's chat a request as if it were typed, the chat shown (a folder's "Make study cards" in the tree).
 * The window gives it; where there is none, nothing offers it.
 */
val LocalChatAsker = staticCompositionLocalOf<((request: String) -> Unit)?> { null }
