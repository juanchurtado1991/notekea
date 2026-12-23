package app.notekea.clips.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.clips.domain.UpdateStep
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.components.NotekeaButtonStyle
import app.notekea.core.presentation.designsystem.components.NotekeaFormDialog
import app.notekea.core.presentation.designsystem.components.NotekeaMutedText
import app.notekea.core.presentation.designsystem.components.feedback.NotekeaProgressBar
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.resources.Res
import app.notekea.resources.clip_cancel
import app.notekea.resources.clip_update_close
import app.notekea.resources.clip_update_copied
import app.notekea.resources.clip_update_done
import app.notekea.resources.clip_update_edited
import app.notekea.resources.clip_update_failed
import app.notekea.resources.clip_update_none
import app.notekea.resources.clip_update_reading
import app.notekea.resources.clip_update_starting
import app.notekea.resources.clip_update_title
import app.notekea.resources.settings_web_failed
import org.jetbrains.compose.resources.stringResource

private const val DIALOG_WIDTH_DP = 520
private const val MOST_NAMED = 5

/**
 * "Update web sources": how far the update is, page by page with a bar, then
 * what it did, how many notes it updated, added and left as they were; Cancel stops it, what is written stays.
 */
@Composable
fun ClipUpdateDialog(state: ClipUpdateState, onIntent: (ClipIntent) -> Unit) {
    if (!state.isShown) return
    val dismiss = { onIntent(ClipIntent.OnUpdateDismiss) }
    val done = state.step as? UpdateStep.Done

    NotekeaFormDialog(
        stringResource(Res.string.clip_update_title),
        dismiss,
        Modifier.width(DIALOG_WIDTH_DP.dp)
    ) {
        val reading = state.step as? UpdateStep.Reading

        when {
            done != null -> Summary(done)
            state.hasFailed -> Failure()
            else -> Progress(reading)
        }

        Row(
            Modifier.fillMaxWidth(),
            Arrangement.End
        ) {
            val isOver = done != null || state.hasFailed
            val close = if (isOver) Res.string.clip_update_close else Res.string.clip_cancel
            val style = if (isOver) NotekeaButtonStyle.PRIMARY else NotekeaButtonStyle.TEXT
            NotekeaButton(stringResource(close), dismiss, style = style)
        }
    }
}

@Composable
private fun Progress(reading: UpdateStep.Reading?) {
    val text = if (reading == null) {
        stringResource(Res.string.clip_update_starting)
    } else {
        stringResource(
            Res.string.clip_update_reading,
            reading.done + 1,
            reading.total,
            reading.url.substringAfter("://")
        )
    }

    NotekeaMutedText(
        text,
        style = MaterialTheme.typography.bodyMedium,
        maxLines = 2
    )

    val fraction = reading?.let {
        it.done.toFloat() / it.total.coerceAtLeast(1)
    }

    NotekeaProgressBar(
        stringResource(Res.string.clip_update_title),
        fraction,
        Modifier.fillMaxWidth()
    )
}

// The update broke before it could count anything: said in the words Settings uses for it.
@Composable
private fun Failure() {
    Text(
        stringResource(Res.string.settings_web_failed),
        style = MaterialTheme.typography.bodyMedium
    )
}

@Composable
private fun Summary(done: UpdateStep.Done) {
    val total = done.read + done.failed

    val text = if (total == 0) {
        stringResource(Res.string.clip_update_none)
    } else {
        stringResource(
            Res.string.clip_update_done,
            done.updated.size,
            done.added.size,
            done.unchanged
        )
    }

    Text(text, style = MaterialTheme.typography.bodyMedium)

    if (done.edited.isNotEmpty()) {
        NotekeaMutedText(stringResource(Res.string.clip_update_edited, namesOf(done.edited)))
    }

    if (done.copied.isNotEmpty()) {
        NotekeaMutedText(stringResource(Res.string.clip_update_copied, namesOf(done.copied)))
    }

    if (done.failed > 0) {
        NotekeaMutedText(stringResource(Res.string.clip_update_failed, done.failed))
    }
}

private fun namesOf(notes: List<RelativePath>): String = notes.joinToString(limit = MOST_NAMED) {
    it.nameWithoutExtension
}

@Preview
@Composable
private fun ClipUpdateDialogPreview() {
    NotekeaPreviewThemes {
        Column(verticalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingL)) {
            ClipUpdateDialog(
                ClipUpdateState(
                    UpdateStep.Reading(
                        11,
                        45,
                        "https://developer.android.com/develop/ui/compose/layouts"
                    ),
                    true
                ),
                {}
            )

            ClipUpdateDialog(
                ClipUpdateState(
                    UpdateStep.Done(
                        listOf(RelativePath("Web sources/Docs.md")),
                        unchanged = 27,
                        failed = 1,
                        edited = listOf(RelativePath("Web sources/Sleep.md")),
                        copied = listOf(RelativePath("Web sources/Docs.md"))
                    ),
                    true
                ),
                {}
            )
        }
    }
}
