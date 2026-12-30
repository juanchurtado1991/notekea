package app.notekea.feature.chat.presentation.view

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import app.notekea.core.ui.language.LocalTextLanguage
import app.notekea.core.web.presentation.BrowserOffer

@Composable
internal fun ChatBrowserOffer(onGoOn: () -> Unit) =
    CompositionLocalProvider(LocalTextLanguage provides LocalReplyLanguage.current.tag) { BrowserOffer(onGoOn) }
