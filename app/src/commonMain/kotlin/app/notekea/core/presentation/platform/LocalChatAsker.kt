package app.notekea.core.presentation.platform

import androidx.compose.runtime.staticCompositionLocalOf

val LocalChatAsker = staticCompositionLocalOf<((request: String) -> Unit)?> { null }
