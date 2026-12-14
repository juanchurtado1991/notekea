package app.notekea.chat.presentation.view

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.presentation.designsystem.components.NotekeaOptionRow
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.resources.Res
import app.notekea.resources.chat_web_search
import app.notekea.resources.chat_web_search_hint
import app.notekea.resources.chat_web_search_request

/**
 * The web offered for [question] (`docs/agent-web.md`): under a question the notes did not hold, and under an answer
 * from them alone, since the chat goes to the web only when asked; [onSearch] sends the request that asks it. The
 * offer names its [topic]: a note's subject ("Ranas"), not the request for it.
 */
@Composable
internal fun ChatWebOffer(question: String, onSearch: (String) -> Unit, topic: String = question) {
    val request = replyString(Res.string.chat_web_search_request, question)

    NotekeaOptionRow(
        title = replyString(Res.string.chat_web_search, topic),
        onClick = { onSearch(request) },
        supportingText = replyString(resource = Res.string.chat_web_search_hint)
    )
}

@Preview
@Composable
private fun ChatWebOfferPreview() {
    NotekeaPreviewThemes { ChatWebOffer(question = "que es ghost serializer", onSearch = {}) }
}
