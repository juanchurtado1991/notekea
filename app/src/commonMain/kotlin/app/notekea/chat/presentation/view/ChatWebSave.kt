package app.notekea.chat.presentation.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.chat.domain.plan.ReadPage
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.components.NotekeaButtonStyle
import app.notekea.core.presentation.designsystem.components.NotekeaMutedText
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.resources.Res
import app.notekea.resources.chat_web_save_add
import app.notekea.resources.chat_web_save_add_es
import app.notekea.resources.chat_web_save_add_request
import app.notekea.resources.chat_web_save_add_request_es
import app.notekea.resources.chat_web_save_ask
import app.notekea.resources.chat_web_save_ask_es
import app.notekea.resources.chat_web_save_new
import app.notekea.resources.chat_web_save_new_es
import app.notekea.resources.chat_web_save_new_request
import app.notekea.resources.chat_web_save_new_request_es
import app.notekea.resources.chat_web_save_no
import app.notekea.resources.chat_web_save_no_es
import org.jetbrains.compose.resources.StringResource

/**
 * After an answer read from the web, what was found offered to keep (the developer's design C, 2026-12-09): a new note,
 * or added to one, each a request naming the pages read, so they are read again and cited; No hides it.
 */
@Composable
internal fun ChatWebSave(question: String, pages: List<ReadPage>, onSave: (String) -> Unit) {
    var isDismissed by remember(question) { mutableStateOf(false) }
    if (isDismissed) return

    val addresses = pages.joinToString(separator = " ") { it.address }
    val asNew = replyString(Res.string.chat_web_save_new_request, question, addresses)
    val asAdded = replyString(Res.string.chat_web_save_add_request, question, addresses)

    Column(verticalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingXs)) {
        NotekeaMutedText(
            text = replyString(resource = Res.string.chat_web_save_ask),
            style = MaterialTheme.typography.bodyMedium
        )

        FlowRow(horizontalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingXs)) {
            NotekeaButton(
                text = replyString(resource = Res.string.chat_web_save_new),
                onClick = { onSave(asNew) },
                style = NotekeaButtonStyle.SECONDARY
            )

            NotekeaButton(
                text = replyString(resource = Res.string.chat_web_save_add),
                onClick = { onSave(asAdded) },
                style = NotekeaButtonStyle.SECONDARY
            )

            NotekeaButton(
                text = replyString(resource = Res.string.chat_web_save_no),
                onClick = { isDismissed = true },
                style = NotekeaButtonStyle.TEXT
            )
        }
    }
}

/** The offer's words in Spanish, for a chat that replies in it ([replyString]). */
internal val WEB_SAVE_SPANISH: Map<StringResource, StringResource> = mapOf(
    Res.string.chat_web_save_ask to Res.string.chat_web_save_ask_es,
    Res.string.chat_web_save_new to Res.string.chat_web_save_new_es,
    Res.string.chat_web_save_add to Res.string.chat_web_save_add_es,
    Res.string.chat_web_save_no to Res.string.chat_web_save_no_es,
    Res.string.chat_web_save_new_request to Res.string.chat_web_save_new_request_es,
    Res.string.chat_web_save_add_request to Res.string.chat_web_save_add_request_es
)

@Preview
@Composable
private fun ChatWebSavePreview() {
    NotekeaPreviewThemes {
        ChatWebSave(
            question = "técnicas para cultivar tomates en macetas",
            pages = listOf(
                ReadPage(address = "https://example.org/tomates", text = "Tomates en macetas")
            ),
            onSave = {}
        )
    }
}
