package app.notekea.core.ui.environment

import androidx.compose.runtime.staticCompositionLocalOf

val LocalChatAsker = staticCompositionLocalOf<((request: String) -> Unit)?> { null }
