package app.notekea.feature.editor.presentation.view

import androidx.compose.runtime.Composable
import app.notekea.core.designsystem.components.NotekeaConfirmDialog
import app.notekea.core.ui.text.formatBytes
import app.notekea.feature.editor.presentation.model.EditorIntent
import app.notekea.feature.editor.presentation.model.VideoToolRequest
import app.notekea.resources.Res
import app.notekea.resources.video_tool_download
import app.notekea.resources.video_tool_message
import app.notekea.resources.video_tool_not_now
import app.notekea.resources.video_tool_title
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun VideoToolQuestion(request: VideoToolRequest, onIntent: (EditorIntent) -> Unit) {
    NotekeaConfirmDialog(
        stringResource(Res.string.video_tool_title),
        pluralStringResource(
            Res.plurals.video_tool_message,
            request.videoCount,
            formatBytes(request.bytes),
            request.videoCount
        ),
        stringResource(Res.string.video_tool_download),
        stringResource(Res.string.video_tool_not_now),
        { onIntent(EditorIntent.OnVideoToolAnswer(true)) },
        { onIntent(EditorIntent.OnVideoToolAnswer(false)) }
    )
}
