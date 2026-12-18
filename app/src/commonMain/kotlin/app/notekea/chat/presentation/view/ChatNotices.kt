package app.notekea.chat.presentation.view

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.llm.domain.ModelReadiness
import app.notekea.core.presentation.designsystem.components.feedback.NotekeaBadgeNotice
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.core.presentation.llm.ModelNotice
import app.notekea.resources.Res
import app.notekea.resources.chat_empty_message
import app.notekea.resources.chat_empty_title
import org.jetbrains.compose.resources.stringResource

/**
 * What the chat shows instead of a conversation: why it cannot answer ([status] that cannot ask), with Settings →
 * AI model ([onModelSettingsOpen]), or the invitation to ask when it can and nothing was asked yet.
 */
@Composable
internal fun ChatNotice(
    status: ModelReadiness,
    onModelSettingsOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (status.canAsk) {
        NotekeaBadgeNotice(
            icon = NotekeaIcons.ChatAnswer,
            title = stringResource(resource = Res.string.chat_empty_title),
            message = stringResource(resource = Res.string.chat_empty_message),
            modifier = modifier
        )
    } else {
        ModelNotice(readiness = status, onChooseModel = onModelSettingsOpen, modifier = modifier)
    }
}

@Preview
@Composable
private fun ChatNoticePreview() {
    NotekeaPreviewThemes {
        Column {
            ChatNotice(
                status = ModelReadiness.READY,
                onModelSettingsOpen = {},
                modifier = Modifier.size(300.dp, 220.dp)
            )

            ChatNotice(
                status = ModelReadiness.NO_MODEL,
                onModelSettingsOpen = {},
                modifier = Modifier.size(300.dp, 260.dp)
            )
        }
    }
}
