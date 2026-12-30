package app.notekea.chat.presentation.view

import androidx.compose.runtime.Composable
import app.notekea.core.presentation.designsystem.components.NotekeaOptionRow
import app.notekea.resources.Res
import app.notekea.resources.chat_web_search
import app.notekea.resources.chat_web_search_hint
import app.notekea.resources.chat_web_search_request

@Composable
internal fun ChatWebOffer(question: String, onSearch: (String) -> Unit, topic: String = question) {
    val request = replyString(Res.string.chat_web_search_request, question)

    NotekeaOptionRow(
        replyString(Res.string.chat_web_search, topic),
        { onSearch(request) },
        supportingText = replyString(Res.string.chat_web_search_hint)
    )
}
