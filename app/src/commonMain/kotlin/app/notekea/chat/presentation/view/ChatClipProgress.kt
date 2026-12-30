package app.notekea.chat.presentation.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.notekea.chat.domain.writing.PageProgress
import app.notekea.core.presentation.designsystem.components.NotekeaMutedText
import app.notekea.core.presentation.designsystem.components.feedback.NotekeaProgressBar
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.resources.Res
import app.notekea.resources.chat_step_clipping
import app.notekea.resources.chat_step_clipping_label
import app.notekea.resources.chat_step_finding
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ChatClipProgress(progress: PageProgress, modifier: Modifier = Modifier) {
    val found = progress.found

    val text = if (found != null) {
        replyString(Res.string.chat_step_finding, found)
    } else {
        replyString(
            Res.string.chat_step_clipping,
            progress.done + 1,
            progress.total,
            progress.url.substringAfter("://")
        )
    }

    val total = progress.total.coerceAtLeast(1)
    val fraction = if (found != null) null else progress.done.toFloat() / total

    Column(modifier.fillMaxWidth(), Arrangement.spacedBy(NotekeaDimensions.SpacingXs)) {
        NotekeaMutedText(text, maxLines = 2)

        NotekeaProgressBar(
            stringResource(Res.string.chat_step_clipping_label),
            fraction,
            Modifier.fillMaxWidth()
        )
    }
}
