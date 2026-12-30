package app.notekea.feature.chat.presentation.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import app.notekea.core.designsystem.components.NotekeaButton
import app.notekea.core.designsystem.components.NotekeaButtonStyle
import app.notekea.core.designsystem.components.NotekeaMutedText
import app.notekea.core.designsystem.theme.NotekeaDimensions
import app.notekea.feature.chat.domain.writing.ReadPage
import app.notekea.resources.Res
import app.notekea.resources.chat_web_save_ask
import app.notekea.resources.chat_web_save_new
import app.notekea.resources.chat_web_save_new_request
import app.notekea.resources.chat_web_save_no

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
        NotekeaMutedText(replyString(Res.string.chat_web_save_ask), style = MaterialTheme.typography.bodyMedium)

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
