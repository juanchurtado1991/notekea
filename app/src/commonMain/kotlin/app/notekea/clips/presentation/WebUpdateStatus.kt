package app.notekea.clips.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.clips.domain.UpdateStep
import app.notekea.core.presentation.designsystem.components.feedback.NotekeaStatusRing
import app.notekea.core.presentation.designsystem.components.layout.NotekeaStatusLabel
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.resources.Res
import app.notekea.resources.clip_update_status
import app.notekea.resources.clip_update_status_tooltip
import org.jetbrains.compose.resources.stringResource

/**
 * The update of the web sources in the status bar: "Web sources · 12 of 45"
 * with a ring that fills while it runs, asked for or on its own; nothing otherwise. A click shows its dialog.
 */
@Composable
fun WebUpdateStatus(state: ClipUpdateState, onIntent: (ClipIntent) -> Unit) {
    val reading = state.step as? UpdateStep.Reading ?: return
    val total = reading.total.coerceAtLeast(1)

    NotekeaStatusLabel(
        stringResource(Res.string.clip_update_status, reading.done + 1, total),
        tooltip = stringResource(Res.string.clip_update_status_tooltip),
        onClick = { onIntent(ClipIntent.OnUpdateShow) },
        leading = { NotekeaStatusRing(reading.done.toFloat() / total) }
    )
}

@Preview
@Composable
private fun WebUpdateStatusPreview() {
    NotekeaPreviewThemes {
        WebUpdateStatus(
            ClipUpdateState(
                UpdateStep.Reading(
                    11,
                    45,
                    "https://developer.android.com/develop/ui"
                )
            ),
            {}
        )
    }
}
