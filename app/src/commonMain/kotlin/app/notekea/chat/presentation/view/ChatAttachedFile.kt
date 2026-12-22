package app.notekea.chat.presentation.view

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import app.notekea.chat.domain.context.AttachedFile
import app.notekea.chat.domain.language.ReplyLanguage
import app.notekea.chat.presentation.model.AttachProblem
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.components.NotekeaButtonStyle
import app.notekea.core.presentation.designsystem.components.NotekeaCard
import app.notekea.core.presentation.designsystem.components.NotekeaIconButton
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.resources.Res
import app.notekea.resources.chat_attach_one_at_a_time
import app.notekea.resources.chat_attach_reading
import app.notekea.resources.chat_attach_unreadable
import app.notekea.resources.chat_attach_unsupported
import app.notekea.resources.chat_attached_cards
import app.notekea.resources.chat_attached_cards_request
import app.notekea.resources.chat_attached_cards_request_en
import app.notekea.resources.chat_attached_cards_request_es
import app.notekea.resources.chat_attached_cut
import app.notekea.resources.chat_attached_note
import app.notekea.resources.chat_attached_note_request
import app.notekea.resources.chat_attached_note_request_en
import app.notekea.resources.chat_attached_note_request_es
import app.notekea.resources.chat_attached_remove
import app.notekea.resources.chat_attached_topics
import app.notekea.resources.chat_attached_topics_request
import app.notekea.resources.chat_attached_topics_request_en
import app.notekea.resources.chat_attached_topics_request_es
import app.notekea.resources.chat_attached_words
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private const val PREVIEW_WIDTH_DP = 360
private const val CARD_SCALE = 0.92f

private val LANDING = spring<IntOffset>(Spring.DampingRatioMediumBouncy)
private const val PREVIEW_WORDS = 1240

private val ACTIONS = listOf(
    AttachedAction(
        Res.string.chat_attached_note,
        Res.string.chat_attached_note_request,
        Res.string.chat_attached_note_request_en,
        Res.string.chat_attached_note_request_es
    ),
    AttachedAction(
        Res.string.chat_attached_topics,
        Res.string.chat_attached_topics_request,
        Res.string.chat_attached_topics_request_en,
        Res.string.chat_attached_topics_request_es
    ),
    AttachedAction(
        Res.string.chat_attached_cards,
        Res.string.chat_attached_cards_request,
        Res.string.chat_attached_cards_request_en,
        Res.string.chat_attached_cards_request_es
    )
)

/**
 * The file dropped on the chat, above the field: its name, kind and size in words, × to take it off, and what to make
 * of it, asked in the chat's [language] when it has one; while it is read, a line; and what to say of the drop.
 */
@Composable
internal fun ChatAttachedFile(
    onRemove: () -> Unit,
    onAsk: (request: String) -> Unit,
    isReading: Boolean,
    attached: AttachedFile?,
    problem: AttachProblem?,
    language: ReplyLanguage? = null
) {
    if (isReading) ReadingLine(onRemove)

    // The card rises into place as the dropped file lands, with a little bounce; taken off, it folds away.
    var shown by remember { mutableStateOf(attached) }
    if (attached != null) shown = attached

    AnimatedVisibility(
        attached != null,
        enter = fadeIn() + slideInVertically(LANDING) {
            it / 2
        } + scaleIn(initialScale = CARD_SCALE),
        exit = fadeOut() + shrinkVertically()
    ) {
        shown?.let {
            AttachedCard(it, onRemove, onAsk, language)
        }
    }

    problem?.let { AttachProblemText(it) }
}

@Composable
private fun AttachedCard(
    attached: AttachedFile,
    onRemove: () -> Unit,
    onAsk: (request: String) -> Unit,
    language: ReplyLanguage?
) {
    NotekeaCard(Modifier.fillMaxWidth().padding(bottom = NotekeaDimensions.SpacingXs)) {
        Column(
            Modifier.padding(NotekeaDimensions.SpacingM),
            Arrangement.spacedBy(NotekeaDimensions.SpacingS)
        ) {
            FileLine(attached, onRemove)

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingXs),
                verticalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingXs)
            ) {
                ACTIONS.forEach { action ->
                    ActionButton(
                        action.label,
                        action.requestIn(language),
                        onAsk
                    )
                }
            }
        }
    }
}

@Composable
private fun FileLine(attached: AttachedFile, onRemove: () -> Unit) {
    val colors = MaterialTheme.colorScheme

    val kind = attached
        .name
        .substringAfterLast('.', "")
        .uppercase()

    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(size = NotekeaDimensions.CompactControlSize)
                .background(colors.primaryContainer, MaterialTheme.shapes.small),
            Alignment.Center
        ) {
            Icon(
                NotekeaIcons.OtherFile,
                null,
                Modifier.size(NotekeaDimensions.IconSize),
                colors.onPrimaryContainer
            )
        }

        val textColumn = Modifier
            .weight(weight = 1f)
            .padding(horizontal = NotekeaDimensions.SpacingS)

        Column(textColumn) {
            Text(
                attached.name,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                stringResource(
                    Res.string.chat_attached_words,
                    kind,
                    attached.words.toString()
                ),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )

            if (attached.isCut) {
                Text(
                    stringResource(Res.string.chat_attached_cut),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
        }

        NotekeaIconButton(
            NotekeaIcons.Close,
            stringResource(Res.string.chat_attached_remove),
            onRemove
        )
    }
}

@Composable
private fun ActionButton(
    label: StringResource,
    request: StringResource,
    onAsk: (request: String) -> Unit
) {
    val asked = stringResource(request)

    NotekeaButton(
        stringResource(label),
        { onAsk(asked) },
        style = NotekeaButtonStyle.SECONDARY
    )
}

@Composable
private fun AttachProblemText(problem: AttachProblem) {
    val text = when (problem) {
        AttachProblem.UNSUPPORTED -> Res.string.chat_attach_unsupported
        AttachProblem.UNREADABLE -> Res.string.chat_attach_unreadable
        AttachProblem.ONE_AT_A_TIME -> Res.string.chat_attach_one_at_a_time
    }

    val isProblem = problem != AttachProblem.ONE_AT_A_TIME
    AttachNote(text, isProblem)
}

// A file still read: what it waits on, and × to stop it, since nothing is sent meanwhile.
@Composable
private fun ReadingLine(onStop: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) {
            AttachNote(Res.string.chat_attach_reading, false)
        }

        NotekeaIconButton(
            NotekeaIcons.Close,
            stringResource(Res.string.chat_attached_remove),
            onStop
        )
    }
}

@Composable
private fun AttachNote(text: StringResource, isProblem: Boolean) {
    val colors = MaterialTheme.colorScheme

    Text(
        stringResource(text),
        Modifier.padding(bottom = NotekeaDimensions.SpacingXs),
        style = MaterialTheme.typography.bodySmall,
        color = if (isProblem) colors.error else colors.onSurfaceVariant
    )
}

@Preview
@Composable
private fun ChatAttachedFilePreview() {
    NotekeaPreviewThemes {
        Column(Modifier.width(PREVIEW_WIDTH_DP.dp)) {
            ChatAttachedFile(
                attached = AttachedFile(
                    "AeroClean_Triptico.pdf",
                    "",
                    PREVIEW_WORDS,
                    false
                ),
                problem = AttachProblem.ONE_AT_A_TIME,
                onRemove = {},
                onAsk = {},
                isReading = false
            )

            ChatAttachedFile(
                attached = null,
                problem = AttachProblem.UNSUPPORTED,
                onRemove = {},
                onAsk = {},
                isReading = false
            )
        }
    }
}
