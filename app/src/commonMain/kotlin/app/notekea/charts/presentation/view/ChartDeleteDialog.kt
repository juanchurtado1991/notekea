package app.notekea.charts.presentation.view

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.charts.presentation.ChartDeletion
import app.notekea.charts.presentation.chartName
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.platform.domain.stacksAlertButtons
import app.notekea.core.presentation.designsystem.components.NotekeaConfirmDialog
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.resources.Res
import app.notekea.resources.chart_delete_confirm
import app.notekea.resources.chart_delete_message
import app.notekea.resources.chart_delete_title
import app.notekea.resources.chart_delete_used
import app.notekea.resources.chart_name_cancel
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Asks before a chart goes to the trash, naming the notes that show it: they will show it as missing. */
@Composable
fun ChartDeleteDialog(
    deletion: ChartDeletion,
    platformConventions: PlatformConventions,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val name = deletion.path.chartName
    val trashed = stringResource(Res.string.chart_delete_message, name)
    val count = deletion.usedBy.size

    val message = if (count == 0) {
        trashed
    } else {
        val notes = deletion.usedBy.joinToString(separator = ", ") { it.nameWithoutExtension }
        trashed + "\n\n" + pluralStringResource(Res.plurals.chart_delete_used, count, count, notes)
    }

    NotekeaConfirmDialog(
        title = stringResource(resource = Res.string.chart_delete_title),
        message = message,
        confirmLabel = stringResource(resource = Res.string.chart_delete_confirm),
        cancelLabel = stringResource(resource = Res.string.chart_name_cancel),
        buttonOrder = platformConventions.dialogButtonOrder,
        onConfirm = onConfirm,
        onDismiss = onDismiss,
        isDestructive = true,
        isStacked = platformConventions.stacksAlertButtons
    )
}

@Preview
@Composable
private fun ChartDeleteDialogPreview() {
    NotekeaPreviewThemes {
        ChartDeleteDialog(
            deletion = ChartDeletion(
                path = RelativePath(value = "Shop/Orders.canvas"),
                usedBy = listOf(RelativePath(value = "Shop.md"), RelativePath(value = "Plan.md"))
            ),
            platformConventions = PreviewPlatformConventions.linux,
            onConfirm = {},
            onDismiss = {}
        )
    }
}
