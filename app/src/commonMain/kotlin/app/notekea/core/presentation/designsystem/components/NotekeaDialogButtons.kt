package app.notekea.core.presentation.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.platform.domain.DialogButtonOrder
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.platform.LocalPlatformConventions

private const val PREVIEW_CANCEL = "Cancel"
private const val PREVIEW_CLIP = "Clip"

/**
 * [buttons] are written from cancel to primary; where the platform's order is [DialogButtonOrder.PRIMARY_THEN_CANCEL]
 * (Windows) they show reversed.
 */
@Composable
fun NotekeaDialogButtons(
    buttons: List<@Composable () -> Unit>,
    modifier: Modifier = Modifier
) {
    val shown = when (LocalPlatformConventions.current.dialogButtonOrder) {
        DialogButtonOrder.CANCEL_THEN_PRIMARY -> buttons
        DialogButtonOrder.PRIMARY_THEN_CANCEL -> buttons.asReversed()
    }

    Row(
        modifier,
        Arrangement.spacedBy(
            NotekeaDimensions.SpacingS,
            Alignment.End
        )
    ) {
        shown.forEach { it() }
    }
}

@Preview
@Composable
private fun NotekeaDialogButtonsPreview() {
    NotekeaPreviewThemes {
        NotekeaDialogButtons(
            listOf(
                {
                    NotekeaButton(
                        PREVIEW_CANCEL,
                        {},
                        style = NotekeaButtonStyle.SECONDARY
                    )
                },
                { NotekeaButton(PREVIEW_CLIP, {}) }
            )
        )
    }
}
