package app.notekea.feature.sync.presentation

import androidx.compose.runtime.Composable
import app.notekea.core.common.files.RelativePath
import app.notekea.core.designsystem.components.NotekeaButton
import app.notekea.resources.Res
import app.notekea.resources.sync_large_kept
import app.notekea.resources.sync_large_ok
import app.notekea.resources.sync_large_title
import org.jetbrains.compose.resources.stringResource

@Composable
fun LargeFilesDialog(files: List<RelativePath>, onDismiss: () -> Unit) = FilesHereDialog(
    files,
    Res.string.sync_large_title,
    Res.string.sync_large_kept,
    onDismiss,
    listOf({ NotekeaButton(stringResource(Res.string.sync_large_ok), onDismiss) })
)
