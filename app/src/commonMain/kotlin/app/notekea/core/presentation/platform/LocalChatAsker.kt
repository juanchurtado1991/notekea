package app.notekea.core.presentation.platform

import androidx.compose.runtime.staticCompositionLocalOf

/** Asks the vault's chat a request as a new task and shows the chat; without one, nothing offers it. */
val LocalChatAsker = staticCompositionLocalOf<((request: String) -> Unit)?> { null }
