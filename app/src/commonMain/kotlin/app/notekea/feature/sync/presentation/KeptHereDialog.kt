package app.notekea.feature.sync.presentation

import androidx.compose.runtime.Composable
import app.notekea.core.common.files.RelativePath
import app.notekea.core.designsystem.components.NotekeaButton
import app.notekea.core.designsystem.components.NotekeaButtonStyle
import app.notekea.resources.Res
import app.notekea.resources.sync_kept_here
import app.notekea.resources.sync_kept_here_keep
import app.notekea.resources.sync_kept_here_share
import app.notekea.resources.sync_kept_here_title
import org.jetbrains.compose.resources.stringResource

/** Closed without an answer, they stay here. */
@Composable
fun KeptHereDialog(files: List<RelativePath>, onSettle: (isShared: Boolean) -> Unit) = FilesHereDialog(
    files,
    Res.string.sync_kept_here_title,
    Res.string.sync_kept_here,
    { onSettle(false) },
    listOf(
        {
            NotekeaButton(
                stringResource(Res.string.sync_kept_here_share),
                { onSettle(true) },
                style = NotekeaButtonStyle.SECONDARY
            )
        },
        { NotekeaButton(stringResource(Res.string.sync_kept_here_keep), { onSettle(false) }) }
    )
)
