package app.notekea.feature.editor.presentation.view

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import app.notekea.core.designsystem.TestTags
import app.notekea.core.designsystem.components.NotekeaButton
import app.notekea.core.designsystem.components.NotekeaButtonStyle
import app.notekea.core.designsystem.components.NotekeaDialogButtons
import app.notekea.core.designsystem.components.NotekeaFormDialog
import app.notekea.core.designsystem.components.feedback.ErrorBanner
import app.notekea.core.designsystem.components.fields.NotekeaLabeledTextField
import app.notekea.feature.editor.presentation.model.CardDraft
import app.notekea.resources.Res
import app.notekea.resources.card_dialog_add
import app.notekea.resources.card_dialog_answer
import app.notekea.resources.card_dialog_cancel
import app.notekea.resources.card_dialog_explanation
import app.notekea.resources.card_dialog_missing
import app.notekea.resources.card_dialog_question
import app.notekea.resources.card_dialog_title
import app.notekea.resources.deck_card_edit_title
import app.notekea.resources.piece_gone
import app.notekea.resources.piece_save
import org.jetbrains.compose.resources.stringResource

private const val DIALOG_WIDTH_DP = 440

@Composable
internal fun CardDialog(
    draft: CardDraft,
    onAdd: (question: String, answer: String) -> Unit,
    onClose: () -> Unit
) {
    var question by rememberSaveable { mutableStateOf(draft.question) }
    var answer by rememberSaveable { mutableStateOf(draft.answer) }
    var isMissing by rememberSaveable { mutableStateOf(false) }
    val missing = stringResource(Res.string.card_dialog_missing)
    val questionFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) { questionFocus.requestFocus() }

    val submit = {
        isMissing = question.isBlank() || answer.isBlank()
        if (!isMissing) onAdd(question.trim(), answer.trim())
    }

    val title = if (draft.isNew) Res.string.card_dialog_title else Res.string.deck_card_edit_title
    val done = if (draft.isNew) Res.string.card_dialog_add else Res.string.piece_save
    val explanation = stringResource(Res.string.card_dialog_explanation)

    NotekeaFormDialog(
        stringResource(title),
        onClose,
        Modifier.width(DIALOG_WIDTH_DP.dp),
        explanation.takeIf { draft.isNew }
    ) {
        NotekeaLabeledTextField(
            stringResource(Res.string.card_dialog_question),
            question,
            { question = it },
            Modifier
                .focusRequester(focusRequester = questionFocus)
                .testTag(TestTags.CARD_QUESTION),
            errorText = missing.takeIf { isMissing }.takeIf { question.isBlank() },
            onSubmit = submit
        )

        NotekeaLabeledTextField(
            stringResource(Res.string.card_dialog_answer),
            answer,
            { answer = it },
            Modifier.testTag(TestTags.CARD_ANSWER),
            errorText = missing.takeIf { isMissing }.takeIf { answer.isBlank() },
            onSubmit = submit
        )

        if (draft.isGone) ErrorBanner(stringResource(Res.string.piece_gone))

        NotekeaDialogButtons(
            listOf(
                {
                    NotekeaButton(
                        stringResource(Res.string.card_dialog_cancel),
                        onClose,
                        style = NotekeaButtonStyle.SECONDARY
                    )
                },
                { NotekeaButton(stringResource(done), submit) }
            ),
            Modifier.fillMaxWidth()
        )
    }
}
