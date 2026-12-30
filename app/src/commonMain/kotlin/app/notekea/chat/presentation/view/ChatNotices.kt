package app.notekea.chat.presentation.view

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.notekea.core.llm.domain.ModelReadiness
import app.notekea.core.presentation.designsystem.components.feedback.NotekeaBadgeNotice
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.core.presentation.llm.ModelNotice
import app.notekea.resources.Res
import app.notekea.resources.chat_empty_message
import app.notekea.resources.chat_empty_title
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ChatNotice(
    status: ModelReadiness,
    onModelSettingsOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (status.canAsk) {
        NotekeaBadgeNotice(
            NotekeaIcons.ChatAnswer,
            stringResource(Res.string.chat_empty_title),
            stringResource(Res.string.chat_empty_message),
            modifier
        )
    } else {
        ModelNotice(status, onModelSettingsOpen, modifier)
    }
}
