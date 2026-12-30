package app.notekea.feature.clips.presentation

import androidx.compose.runtime.Composable
import app.notekea.core.designsystem.components.feedback.NotekeaStatusRing
import app.notekea.core.designsystem.components.layout.NotekeaStatusLabel
import app.notekea.feature.clips.domain.update.UpdateStep
import app.notekea.resources.Res
import app.notekea.resources.clip_update_status
import app.notekea.resources.clip_update_status_tooltip
import org.jetbrains.compose.resources.stringResource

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
