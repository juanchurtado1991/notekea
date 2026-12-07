package app.notekea.charts.presentation.view

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.charts.presentation.chartName
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.presentation.notesErrorMessage
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.components.NotekeaButtonStyle
import app.notekea.core.presentation.designsystem.components.NotekeaDialogButtons
import app.notekea.core.presentation.designsystem.components.NotekeaFormDialog
import app.notekea.core.presentation.designsystem.components.fields.NotekeaTextField
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.resources.Res
import app.notekea.resources.chart_name_cancel
import app.notekea.resources.chart_name_hint
import app.notekea.resources.chart_rename_confirm
import app.notekea.resources.chart_rename_title
import org.jetbrains.compose.resources.stringResource

private const val DIALOG_WIDTH_DP = 420

/** A chart's new name, starting from its own; [error] says why one was refused. */
@Composable
fun ChartRenameDialog(
    path: RelativePath,
    platformConventions: PlatformConventions,
    onRename: (String) -> Unit,
    onDismiss: () -> Unit,
    error: NotesError?
) {
    var name by remember(path) { mutableStateOf(value = path.chartName) }
    val focus = remember { FocusRequester() }
    val rename = { onRename(name) }

    NotekeaFormDialog(
        title = stringResource(resource = Res.string.chart_rename_title),
        onDismiss = onDismiss,
        modifier = Modifier.width(width = DIALOG_WIDTH_DP.dp)
    ) {
        NotekeaTextField(
            value = name,
            onValueChange = { name = it },
            modifier = Modifier.fillMaxWidth().focusRequester(focusRequester = focus),
            placeholder = stringResource(resource = Res.string.chart_name_hint),
            errorText = error?.let {
                notesErrorMessage(error = it, platformConventions = platformConventions)
            },
            onSubmit = rename
        )

        NotekeaDialogButtons(
            buttonOrder = platformConventions.dialogButtonOrder,
            buttons = listOf(
                {
                    NotekeaButton(
                        text = stringResource(resource = Res.string.chart_name_cancel),
                        onClick = onDismiss,
                        style = NotekeaButtonStyle.SECONDARY
                    )
                },
                {
                    NotekeaButton(
                        text = stringResource(resource = Res.string.chart_rename_confirm),
                        onClick = rename
                    )
                }
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }

    LaunchedEffect(Unit) { focus.requestFocus() }
}

@Preview
@Composable
private fun ChartRenameDialogPreview() {
    NotekeaPreviewThemes {
        ChartRenameDialog(
            path = RelativePath(value = "Shop/Orders.canvas"),
            platformConventions = PreviewPlatformConventions.linux,
            onRename = {},
            onDismiss = {},
            error = null
        )
    }
}
