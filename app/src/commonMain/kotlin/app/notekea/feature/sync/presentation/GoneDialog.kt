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
import app.notekea.core.designsystem.components.NotekeaButtonStyle
import app.notekea.core.designsystem.components.NotekeaFormDialog
import app.notekea.core.designsystem.components.NotekeaOptionRow
import app.notekea.feature.sync.domain.GoneChoice
import app.notekea.resources.Res
import app.notekea.resources.sync_gone_bring_back
import app.notekea.resources.sync_gone_bring_back_hint
import app.notekea.resources.sync_gone_delete
import app.notekea.resources.sync_gone_delete_hint
import app.notekea.resources.sync_gone_explain
import app.notekea.resources.sync_gone_title
import app.notekea.resources.sync_repair_later
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private const val DIALOG_WIDTH_DP = 520
private const val LIST_MAX_HEIGHT_DP = 160

@Composable
fun GoneDialog(
    notes: List<RelativePath>,
    onChoose: (GoneChoice) -> Unit,
    onDismiss: () -> Unit
) {
    NotekeaFormDialog(
        pluralStringResource(Res.plurals.sync_gone_title, notes.size, notes.size),
        onDismiss,
        Modifier.width(DIALOG_WIDTH_DP.dp),
        stringResource(Res.string.sync_gone_explain)
    ) {
        FileNames(notes.map { it.bare() }, LIST_MAX_HEIGHT_DP.dp)

        NotekeaOptionRow(
            stringResource(Res.string.sync_gone_bring_back),
            { onChoose(GoneChoice.BRING_BACK) },
            supportingText = stringResource(Res.string.sync_gone_bring_back_hint),
            isSuggested = true
        )

        NotekeaOptionRow(
            stringResource(Res.string.sync_gone_delete),
            { onChoose(GoneChoice.DELETE) },
            supportingText = stringResource(Res.string.sync_gone_delete_hint)
        )

        Row(Modifier.fillMaxWidth(), Arrangement.End) {
            NotekeaButton(
                stringResource(Res.string.sync_repair_later),
                onDismiss,
                style = NotekeaButtonStyle.SECONDARY
            )
        }
    }
}
