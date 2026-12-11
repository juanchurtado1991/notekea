package app.notekea.chat.presentation.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.chat.domain.AnswerFeedback
import app.notekea.chat.domain.FeedbackExpected
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.components.NotekeaButtonStyle
import app.notekea.core.presentation.designsystem.components.NotekeaIconButton
import app.notekea.core.presentation.designsystem.components.NotekeaMutedText
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.resources.Res
import app.notekea.resources.chat_answer_save
import app.notekea.resources.chat_answer_save_es
import app.notekea.resources.chat_answer_save_request
import app.notekea.resources.chat_answer_save_request_es
import app.notekea.resources.chat_feedback_bad
import app.notekea.resources.chat_feedback_bad_es
import app.notekea.resources.chat_feedback_expected
import app.notekea.resources.chat_feedback_expected_es
import app.notekea.resources.chat_feedback_good
import app.notekea.resources.chat_feedback_good_es
import app.notekea.resources.chat_feedback_no_change
import app.notekea.resources.chat_feedback_no_change_es
import app.notekea.resources.chat_feedback_not_understood
import app.notekea.resources.chat_feedback_not_understood_es
import app.notekea.resources.chat_feedback_noted
import app.notekea.resources.chat_feedback_noted_es
import app.notekea.resources.chat_feedback_other
import app.notekea.resources.chat_feedback_other_es
import app.notekea.resources.chat_feedback_wrong_note
import app.notekea.resources.chat_feedback_wrong_note_es
import org.jetbrains.compose.resources.StringResource

/**
 * The thumbs under a finished turn (the developer's design B with C, 2026-12-09): up or down, quiet; a thumbs down
 * asks once what was expected, which may be skipped, and thanks the person for the answer.
 */
@Composable
internal fun ChatFeedback(
    onRate: (Boolean) -> Unit,
    onExpected: (FeedbackExpected) -> Unit,
    feedback: AnswerFeedback?,
    onSave: (() -> Unit)? = null
) {
    Column(verticalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingXs)) {
        Row {
            NotekeaIconButton(
                icon = NotekeaIcons.ChatGood,
                label = replyString(resource = Res.string.chat_feedback_good),
                onClick = { onRate(true) },
                isMarked = feedback?.isGood == true
            )

            NotekeaIconButton(
                icon = NotekeaIcons.ChatBad,
                label = replyString(resource = Res.string.chat_feedback_bad),
                onClick = { onRate(false) },
                isMarked = feedback?.isGood == false
            )

            // Beside the thumbs, quiet (the developer's design B, 2026-12-10).
            if (onSave != null) {
                NotekeaButton(
                    text = replyString(resource = Res.string.chat_answer_save),
                    onClick = onSave,
                    style = NotekeaButtonStyle.TEXT
                )
            }
        }

        val isBad = feedback?.isGood == false

        when {
            isBad && feedback.expected == null -> Expected(onExpected = onExpected)
            isBad -> NotekeaMutedText(text = replyString(resource = Res.string.chat_feedback_noted))
        }
    }
}

@Composable
private fun Expected(onExpected: (FeedbackExpected) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingXs)) {
        NotekeaMutedText(
            text = replyString(resource = Res.string.chat_feedback_expected),
            style = MaterialTheme.typography.bodyMedium
        )

        FlowRow(horizontalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingXs)) {
            FeedbackExpected.entries.forEach { expected ->
                NotekeaButton(
                    text = replyString(resource = labelOf(expected = expected)),
                    onClick = { onExpected(expected) },
                    style = NotekeaButtonStyle.SECONDARY
                )
            }
        }
    }
}

private fun labelOf(expected: FeedbackExpected): StringResource = when (expected) {
    FeedbackExpected.NO_CHANGE -> Res.string.chat_feedback_no_change
    FeedbackExpected.WRONG_NOTE -> Res.string.chat_feedback_wrong_note
    FeedbackExpected.NOT_UNDERSTOOD -> Res.string.chat_feedback_not_understood
    FeedbackExpected.OTHER -> Res.string.chat_feedback_other
}

/** The thumbs' words in Spanish, for a chat that replies in it ([replyString]). */
internal val FEEDBACK_SPANISH: Map<StringResource, StringResource> = mapOf(
    Res.string.chat_feedback_good to Res.string.chat_feedback_good_es,
    Res.string.chat_feedback_bad to Res.string.chat_feedback_bad_es,
    Res.string.chat_feedback_expected to Res.string.chat_feedback_expected_es,
    Res.string.chat_feedback_no_change to Res.string.chat_feedback_no_change_es,
    Res.string.chat_feedback_wrong_note to Res.string.chat_feedback_wrong_note_es,
    Res.string.chat_feedback_not_understood to Res.string.chat_feedback_not_understood_es,
    Res.string.chat_feedback_other to Res.string.chat_feedback_other_es,
    Res.string.chat_feedback_noted to Res.string.chat_feedback_noted_es,
    Res.string.chat_answer_save to Res.string.chat_answer_save_es,
    Res.string.chat_answer_save_request to Res.string.chat_answer_save_request_es
)

@Preview
@Composable
private fun ChatFeedbackPreview() {
    NotekeaPreviewThemes {
        ChatFeedback(feedback = AnswerFeedback(isGood = false), onRate = {}, onExpected = {})
    }
}
