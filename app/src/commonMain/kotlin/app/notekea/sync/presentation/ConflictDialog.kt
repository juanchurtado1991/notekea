package app.notekea.sync.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.platform.domain.DialogButtonOrder
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.components.NotekeaButtonStyle
import app.notekea.core.presentation.designsystem.components.NotekeaCard
import app.notekea.core.presentation.designsystem.components.NotekeaDialogButtons
import app.notekea.core.presentation.designsystem.components.NotekeaFormDialog
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.resources.Res
import app.notekea.resources.sync_conflict_explain
import app.notekea.resources.sync_conflict_mine
import app.notekea.resources.sync_conflict_theirs
import app.notekea.resources.sync_conflict_title
import app.notekea.resources.sync_keep_both
import app.notekea.resources.sync_keep_mine
import app.notekea.resources.sync_keep_theirs
import app.notekea.sync.domain.ConflictChoice
import org.jetbrains.compose.resources.stringResource

private const val DIALOG_WIDTH_DP = 860
private const val DIALOG_HEIGHT_DP = 560

/**
 * A note changed in two places, both versions side by side as written (ours on the left), and what to keep: mine,
 * theirs, or both ([onChoose]). Esc or a click outside leaves it for later ([onDismiss]).
 */
@Composable
fun ConflictDialog(
    review: ConflictReview,
    buttonOrder: DialogButtonOrder,
    onChoose: (ConflictChoice) -> Unit,
    onDismiss: () -> Unit
) {
    NotekeaFormDialog(
        stringResource(
            resource = Res.string.sync_conflict_title,
            review.note.nameWithoutExtension
        ),
        onDismiss,
        Modifier.size(DIALOG_WIDTH_DP.dp, DIALOG_HEIGHT_DP.dp),
        stringResource(Res.string.sync_conflict_explain)
    ) {
        Row(
            Modifier.weight(1f),
            Arrangement.spacedBy(NotekeaDimensions.SpacingM)
        ) {
            Version(
                stringResource(Res.string.sync_conflict_mine),
                review.mine
            )

            Version(
                stringResource(Res.string.sync_conflict_theirs),
                review.theirs
            )
        }

        Choices(buttonOrder, onChoose)
    }
}

@Composable
private fun RowScope.Version(title: String, text: String) {
    Column(
        Modifier.weight(1f).fillMaxHeight(),
        Arrangement.spacedBy(NotekeaDimensions.SpacingXs)
    ) {
        Text(
            title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        NotekeaCard(Modifier.fillMaxWidth().weight(1f)) {
            Text(
                text,
                Modifier
                    .verticalScroll(state = rememberScrollState())
                    .padding(NotekeaDimensions.SpacingM),
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
            )
        }
    }
}

@Composable
private fun Choices(buttonOrder: DialogButtonOrder, onChoose: (ConflictChoice) -> Unit) {
    NotekeaDialogButtons(
        buttonOrder,
        listOf(
            {
                NotekeaButton(
                    stringResource(Res.string.sync_keep_both),
                    { onChoose(ConflictChoice.BOTH) },
                    style = NotekeaButtonStyle.SECONDARY
                )
            },
            {
                NotekeaButton(
                    stringResource(Res.string.sync_keep_theirs),
                    { onChoose(ConflictChoice.THEIRS) },
                    style = NotekeaButtonStyle.SECONDARY
                )
            },
            {
                NotekeaButton(
                    stringResource(Res.string.sync_keep_mine),
                    { onChoose(ConflictChoice.MINE) }
                )
            }
        ),
        Modifier.fillMaxWidth()
    )
}

@Preview
@Composable
private fun ConflictDialogPreview() {
    NotekeaPreviewThemes {
        ConflictDialog(
            ConflictReview(
                RelativePath("Plan.md"),
                "# Plan\n\nBuy seeds on Monday.\n",
                "# Plan\n\nBuy seeds on Friday.\n"
            ),
            DialogButtonOrder.CANCEL_THEN_PRIMARY,
            {},
            {}
        )
    }
}
