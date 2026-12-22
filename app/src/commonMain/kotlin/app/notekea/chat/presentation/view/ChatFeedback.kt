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
import app.notekea.resources.chat_answer_save_request
import app.notekea.resources.chat_feedback_bad
import app.notekea.resources.chat_feedback_expected
import app.notekea.resources.chat_feedback_good
import app.notekea.resources.chat_feedback_no_change
import app.notekea.resources.chat_feedback_not_understood
import app.notekea.resources.chat_feedback_noted
import app.notekea.resources.chat_feedback_other
import app.notekea.resources.chat_feedback_wrong_note
import org.jetbrains.compose.resources.StringResource

/** The thumbs under a finished turn; a thumbs down asks once, skippably, what was expected, and thanks the person. */
@Composable
internal fun ChatFeedback(
    onRate: (Boolean) -> Unit,
    onExpected: (FeedbackExpected) -> Unit,
    feedback: AnswerFeedback?,
    onSave: (() -> Unit)? = null
) {
    Column(verticalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingXs)) {
        Row {
            NotekeaIconButton(
                NotekeaIcons.ChatGood,
                replyString(Res.string.chat_feedback_good),
                { onRate(true) },
                isMarked = feedback?.isGood == true
            )

            NotekeaIconButton(
                NotekeaIcons.ChatBad,
                replyString(Res.string.chat_feedback_bad),
                { onRate(false) },
                isMarked = feedback?.isGood == false
            )

            // Beside the thumbs, quiet.
            if (onSave != null) {
                NotekeaButton(
                    replyString(Res.string.chat_answer_save),
                    onSave,
                    style = NotekeaButtonStyle.TEXT
                )
            }
        }

        val isBad = feedback?.isGood == false

        when {
            isBad && feedback.expected == null -> Expected(onExpected)
            isBad -> NotekeaMutedText(replyString(Res.string.chat_feedback_noted))
        }
    }
}

@Composable
private fun Expected(onExpected: (FeedbackExpected) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingXs)) {
        NotekeaMutedText(
            replyString(Res.string.chat_feedback_expected),
            style = MaterialTheme.typography.bodyMedium
        )

        FlowRow(horizontalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingXs)) {
            FeedbackExpected.entries.forEach { expected ->
                NotekeaButton(
                    replyString(labelOf(expected)),
                    { onExpected(expected) },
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

@Preview
@Composable
private fun ChatFeedbackPreview() {
    NotekeaPreviewThemes {
        ChatFeedback(feedback = AnswerFeedback(false), onRate = {}, onExpected = {})
    }
}
