package app.notekea.feature.charts.presentation.view

import androidx.compose.runtime.Composable
import app.notekea.core.common.files.ChartFile
import app.notekea.core.designsystem.components.NotekeaConfirmDialog
import app.notekea.feature.charts.presentation.ChartDeletion
import app.notekea.resources.Res
import app.notekea.resources.chart_delete_confirm
import app.notekea.resources.chart_delete_message
import app.notekea.resources.chart_delete_title
import app.notekea.resources.chart_delete_used
import app.notekea.resources.chart_name_cancel
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun ChartDeleteDialog(
    deletion: ChartDeletion,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val name = ChartFile.nameOf(deletion.path)
    val trashed = stringResource(Res.string.chart_delete_message, name)
    val count = deletion.usedBy.size

    val message = if (count == 0) {
        trashed
    } else {
        val notes = deletion.usedBy.joinToString(", ") { it.nameWithoutExtension }
        trashed + "\n\n" + pluralStringResource(Res.plurals.chart_delete_used, count, count, notes)
    }

    NotekeaConfirmDialog(
        stringResource(Res.string.chart_delete_title),
        message,
        stringResource(Res.string.chart_delete_confirm),
        stringResource(Res.string.chart_name_cancel),
        onConfirm,
        onDismiss,
        isDestructive = true
    )
}
