package app.notekea.chat.presentation.view

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.chat.domain.language.ReplyLanguage
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.platform.LocalTextLanguage
import app.notekea.core.web.presentation.BrowserOffer

/** The browser offered under a reply, in the reply's language as the rest of it. */
@Composable
internal fun ChatBrowserOffer(onGoOn: () -> Unit) =
    CompositionLocalProvider(LocalTextLanguage provides LocalReplyLanguage.current.tag) { BrowserOffer(onGoOn) }

@Preview
@Composable
private fun ChatBrowserOfferPreview() {
    NotekeaPreviewThemes {
        CompositionLocalProvider(LocalReplyLanguage provides ReplyLanguage.SPANISH) { ChatBrowserOffer({}) }
    }
}
