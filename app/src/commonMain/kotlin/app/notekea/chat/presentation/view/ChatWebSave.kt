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
import app.notekea.resources.chat_web_save_new
import app.notekea.resources.chat_web_save_new_request
import app.notekea.resources.chat_web_save_no

/**
 * Under an answer read from the web, an offer to keep it: a new note, asked with the pages read so they are read again
 * and cited ([onSave]), or No ([onClose]).
 */
@Composable
internal fun ChatWebSave(
    question: String,
    pages: List<ReadPage>,
    onSave: (String) -> Unit,
    onClose: () -> Unit
) {
    val addresses = pages.joinToString(" ") { it.address }
    val asNew = replyString(Res.string.chat_web_save_new_request, question, addresses)

    Column(verticalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingXs)) {
        NotekeaMutedText(
            replyString(Res.string.chat_web_save_ask),
            style = MaterialTheme.typography.bodyMedium
        )

        FlowRow(horizontalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingXs)) {
            NotekeaButton(
                replyString(Res.string.chat_web_save_new),
                { onSave(asNew) },
                style = NotekeaButtonStyle.SECONDARY
            )

            NotekeaButton(
                replyString(Res.string.chat_web_save_no),
                onClose,
                style = NotekeaButtonStyle.TEXT
            )
        }
    }
}

@Preview
@Composable
private fun ChatWebSavePreview() {
    NotekeaPreviewThemes {
        ChatWebSave(
            "técnicas para cultivar tomates en macetas",
            listOf(
                ReadPage("https://example.org/tomates", "Tomates en macetas")
            ),
            {},
            {}
        )
    }
}
