package app.notekea.feature.sync.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.notekea.core.common.files.RelativePath
import app.notekea.core.designsystem.components.NotekeaButton
import app.notekea.core.designsystem.components.NotekeaFormDialog
import app.notekea.resources.Res
import app.notekea.resources.sync_large_ok
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private const val DIALOG_WIDTH_DP = 480

private const val LIST_MAX_HEIGHT_DP = 240

/** What stays on this computer, and why. */
@Composable
fun FilesHereDialog(
    files: List<RelativePath>,
    title: StringResource,
    reason: StringResource,
    onDismiss: () -> Unit
) {
    NotekeaFormDialog(
        stringResource(title),
        onDismiss,
        Modifier.width(DIALOG_WIDTH_DP.dp),
        stringResource(reason)
    ) {
        FileNames(files.map { it.value }, LIST_MAX_HEIGHT_DP.dp)

        Row(Modifier.fillMaxWidth(), Arrangement.End) {
            NotekeaButton(stringResource(Res.string.sync_large_ok), onDismiss)
        }
    }
}
