package app.notekea.editor.presentation.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.presentation.TestTags
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.components.NotekeaButtonStyle
import app.notekea.core.presentation.designsystem.components.NotekeaFormDialog
import app.notekea.core.presentation.designsystem.components.fields.NotekeaTextField
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.editor.presentation.model.CardDraft
import app.notekea.resources.Res
import app.notekea.resources.card_dialog_add
import app.notekea.resources.card_dialog_answer
import app.notekea.resources.card_dialog_cancel
import app.notekea.resources.card_dialog_explanation
import app.notekea.resources.card_dialog_missing
import app.notekea.resources.card_dialog_question
import app.notekea.resources.card_dialog_title
import app.notekea.resources.deck_card_edit_title
import app.notekea.resources.piece_save
import org.jetbrains.compose.resources.stringResource

private const val DIALOG_WIDTH_DP = 440
private const val PREVIEW_ANSWER = "650 USD"

/**
 * A study card written by hand: its question and its answer (the selection, when there was one), added at the note's
 * end with [onAdd], or the note's own card, saved with it; a field left empty is said, and nothing is written.
 */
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
        CardField(
            stringResource(Res.string.card_dialog_question),
            question,
            { question = it },
            error = missing.takeIf { isMissing }.takeIf { question.isBlank() },
            onSubmit = submit,
            modifier = Modifier
                .focusRequester(focusRequester = questionFocus)
                .testTag(TestTags.CARD_QUESTION)
        )

        CardField(
            stringResource(Res.string.card_dialog_answer),
            answer,
            { answer = it },
            error = missing.takeIf { isMissing }.takeIf { answer.isBlank() },
            onSubmit = submit,
            modifier = Modifier.testTag(TestTags.CARD_ANSWER)
        )

        Row(
            Modifier.fillMaxWidth(),
            Arrangement.spacedBy(
                NotekeaDimensions.SpacingS,
                Alignment.End
            )
        ) {
            NotekeaButton(
                stringResource(Res.string.card_dialog_cancel),
                onClose,
                style = NotekeaButtonStyle.SECONDARY
            )

            NotekeaButton(stringResource(done), submit)
        }
    }
}

@Composable
private fun CardField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    onSubmit: () -> Unit,
    error: String?,
    modifier: Modifier = Modifier
) {
    Column(verticalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingXs)) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        NotekeaTextField(
            value,
            onChange,
            modifier.fillMaxWidth().semantics { contentDescription = label },
            errorText = error,
            onSubmit = onSubmit
        )
    }
}

@Preview
@Composable
private fun CardDialogPreview() {
    NotekeaPreviewThemes {
        CardDialog(CardDraft(PREVIEW_ANSWER), { _, _ -> }, {})
    }
}
