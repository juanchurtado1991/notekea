package app.notekea.core.presentation.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.presentation.designsystem.components.NotekeaConfirmDialog
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.resources.Res
import app.notekea.resources.close_unsaved_cancel
import app.notekea.resources.close_unsaved_confirm
import app.notekea.resources.close_unsaved_message
import app.notekea.resources.close_unsaved_title
import org.jetbrains.compose.resources.stringResource

/** Asks before closing when [guard] found text that no disk took. */
@Composable
fun WindowCloseQuestion(guard: WindowCloseGuard) {
    guard.question?.let { QuestionDialog(it::complete) }
}

@Composable
private fun QuestionDialog(onAnswer: (Boolean) -> Unit) {
    NotekeaConfirmDialog(
        stringResource(Res.string.close_unsaved_title),
        stringResource(Res.string.close_unsaved_message),
        stringResource(Res.string.close_unsaved_confirm),
        stringResource(Res.string.close_unsaved_cancel),
        { onAnswer(true) },
        { onAnswer(false) },
        isDestructive = true
    )
}

@Preview
@Composable
private fun WindowCloseQuestionPreview() {
    NotekeaPreviewThemes { QuestionDialog {} }
}
