package app.notekea.chat.presentation.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.chat.domain.writing.ReadPage
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.components.NotekeaButtonStyle
import app.notekea.core.presentation.designsystem.components.NotekeaMutedText
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.resources.Res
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
 * Under an answer read from the web, what it found offered to keep: a new note, asked with the pages read so they are
 * read again and cited, or No. Each answer closes the offer ([onClose]); a note was never added to an old one.
 */
@Composable
internal fun ChatWebSave(
    question: String,
    pages: List<ReadPage>,
    onSave: (String) -> Unit,
    onClose: () -> Unit
) {
    val addresses = pages.joinToString(separator = " ") { it.address }
    val asNew = replyString(Res.string.chat_web_save_new_request, question, addresses)

    // Kept: the request is sent and the offer answered.
    fun keep(request: String) {
        onSave(request)
        onClose()
    }

    Column(verticalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingXs)) {
        NotekeaMutedText(
            text = replyString(resource = Res.string.chat_web_save_ask),
            style = MaterialTheme.typography.bodyMedium
        )

        FlowRow(horizontalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingXs)) {
            NotekeaButton(
                text = replyString(resource = Res.string.chat_web_save_new),
                onClick = { keep(asNew) },
                style = NotekeaButtonStyle.SECONDARY
            )

            NotekeaButton(
                text = replyString(resource = Res.string.chat_web_save_no),
                onClick = onClose,
                style = NotekeaButtonStyle.TEXT
            )
        }
    }
}

/** The offer's words in Spanish, for a chat that replies in it ([replyString]). */
internal val WEB_SAVE_SPANISH: Map<StringResource, StringResource> = mapOf(
    Res.string.chat_web_save_ask to Res.string.chat_web_save_ask_es,
    Res.string.chat_web_save_new to Res.string.chat_web_save_new_es,
    Res.string.chat_web_save_no to Res.string.chat_web_save_no_es,
    Res.string.chat_web_save_new_request to Res.string.chat_web_save_new_request_es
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
            onSave = {},
            onClose = {}
        )
    }
}
