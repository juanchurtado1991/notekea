package app.notekea.feature.sync.presentation

import androidx.compose.runtime.Composable
import app.notekea.core.common.files.RelativePath
import app.notekea.resources.Res
import app.notekea.resources.sync_kept_here
import app.notekea.resources.sync_kept_here_title

@Composable
fun KeptHereDialog(files: List<RelativePath>, onDismiss: () -> Unit) =
    FilesHereDialog(files, Res.string.sync_kept_here_title, Res.string.sync_kept_here, onDismiss)
