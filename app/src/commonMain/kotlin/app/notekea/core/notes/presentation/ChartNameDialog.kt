package app.notekea.core.notes.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import app.notekea.core.notes.domain.ChartFile
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.components.NotekeaButtonStyle
import app.notekea.core.presentation.designsystem.components.NotekeaDialogButtons
import app.notekea.core.presentation.designsystem.components.NotekeaFormDialog
import app.notekea.core.presentation.designsystem.components.NotekeaListItem
import app.notekea.core.presentation.designsystem.components.fields.NotekeaTextField
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.resources.Res
import app.notekea.resources.chart_name_cancel
import app.notekea.resources.chart_name_create
import app.notekea.resources.chart_name_explain
import app.notekea.resources.chart_name_hint
import app.notekea.resources.chart_name_insert
import app.notekea.resources.chart_name_new
import app.notekea.resources.chart_name_saved
import app.notekea.resources.charts_new
import org.jetbrains.compose.resources.stringResource

private const val DIALOG_WIDTH_DP = 420
private const val LIST_MAX_DP = 220

/**
 * A new chart's name, which Create needs; with the vault's [charts] it is Insert chart, where one of them is picked
 * instead ([onPick]). [error] says why the name was refused.
 */
@Composable
fun ChartNameDialog(
    charts: List<RelativePath>,
    platformConventions: PlatformConventions,
    onCreate: (String) -> Unit,
    onPick: (RelativePath) -> Unit,
    onDismiss: () -> Unit,
    error: NotesError?
) {
    var name by remember { mutableStateOf(value = "") }
    val focus = remember { FocusRequester() }
    val isPicking = charts.isNotEmpty()
    val create = { onCreate(name) }

    val title = if (isPicking) Res.string.chart_name_insert else Res.string.charts_new
    val explanation = stringResource(resource = Res.string.chart_name_explain)

    NotekeaFormDialog(
        title = stringResource(resource = title),
        onDismiss = onDismiss,
        modifier = Modifier.width(width = DIALOG_WIDTH_DP.dp),
        explanation = explanation.takeUnless { isPicking }
    ) {
        if (isPicking) SavedCharts(charts = charts, onPick = onPick)

        Column(verticalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingXs)) {
            if (isPicking) Subtitle(text = stringResource(resource = Res.string.chart_name_new))

            NotekeaTextField(
                value = name,
                onValueChange = { name = it },
                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester = focus),
                placeholder = stringResource(resource = Res.string.chart_name_hint),
                errorText = error?.let {
                    notesErrorMessage(error = it, platformConventions = platformConventions)
                },
                onSubmit = create
            )
        }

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
                        text = stringResource(resource = Res.string.chart_name_create),
                        onClick = create
                    )
                }
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }

    LaunchedEffect(Unit) { focus.requestFocus() }
}

// The vault's charts, by name and folder: a click embeds one.
@Composable
private fun SavedCharts(charts: List<RelativePath>, onPick: (RelativePath) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingXs)) {
        Subtitle(text = stringResource(resource = Res.string.chart_name_saved))

        Column(
            modifier = Modifier
                .heightIn(max = LIST_MAX_DP.dp)
                .verticalScroll(state = rememberScrollState())
        ) {
            charts.forEach { path ->
                NotekeaListItem(
                    title = path.name.removeSuffix(suffix = ChartFile.EXTENSION),
                    onClick = { onPick(path) },
                    supportingText = path.parent?.takeUnless { it.isRoot }?.value
                )
            }
        }
    }
}

@Composable
private fun Subtitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Preview
@Composable
private fun ChartNameDialogPreview() {
    NotekeaPreviewThemes {
        ChartNameDialog(
            charts = listOf(
                RelativePath(value = "Shop/Orders.canvas"),
                RelativePath(value = "Plan.canvas")
            ),
            error = null,
            platformConventions = PreviewPlatformConventions.linux,
            onCreate = {},
            onPick = {},
            onDismiss = {}
        )
    }
}
