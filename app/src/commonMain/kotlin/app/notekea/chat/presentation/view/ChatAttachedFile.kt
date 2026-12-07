package app.notekea.chat.presentation.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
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
import app.notekea.resources.chat_drop_formats
import app.notekea.resources.chat_drop_title
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private const val PREVIEW_WIDTH_DP = 360
private const val PREVIEW_WORDS = 1240
private const val WASH_ALPHA = 0.55f

private val DASH = 6.dp
private val GAP = 4.dp

private val ACTIONS = listOf(
    AttachedAction(
        label = Res.string.chat_attached_note,
        request = Res.string.chat_attached_note_request,
        english = Res.string.chat_attached_note_request_en,
        spanish = Res.string.chat_attached_note_request_es
    ),
    AttachedAction(
        label = Res.string.chat_attached_topics,
        request = Res.string.chat_attached_topics_request,
        english = Res.string.chat_attached_topics_request_en,
        spanish = Res.string.chat_attached_topics_request_es
    ),
    AttachedAction(
        label = Res.string.chat_attached_cards,
        request = Res.string.chat_attached_cards_request,
        english = Res.string.chat_attached_cards_request_en,
        spanish = Res.string.chat_attached_cards_request_es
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
    if (isReading) ReadingLine(onStop = onRemove)

    if (attached != null) {
        AttachedCard(attached = attached, onRemove = onRemove, onAsk = onAsk, language = language)
    }

    problem?.let { AttachProblemText(problem = it) }
}

@Composable
private fun AttachedCard(
    attached: AttachedFile,
    onRemove: () -> Unit,
    onAsk: (request: String) -> Unit,
    language: ReplyLanguage?
) {
    NotekeaCard(modifier = Modifier.fillMaxWidth().padding(bottom = NotekeaDimensions.SpacingXs)) {
        Column(
            modifier = Modifier.padding(all = NotekeaDimensions.SpacingM),
            verticalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingS)
        ) {
            FileLine(attached = attached, onRemove = onRemove)

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingXs),
                verticalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingXs)
            ) {
                ACTIONS.forEach { action ->
                    ActionButton(
                        label = action.label,
                        request = action.requestIn(language = language),
                        onAsk = onAsk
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
        .substringAfterLast(delimiter = '.', missingDelimiterValue = "")
        .uppercase()

    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(size = NotekeaDimensions.CompactControlSize)
                .background(color = colors.primaryContainer, shape = MaterialTheme.shapes.small),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = NotekeaIcons.OtherFile,
                contentDescription = null,
                modifier = Modifier.size(size = NotekeaDimensions.IconSize),
                tint = colors.onPrimaryContainer
            )
        }

        val textColumn = Modifier
            .weight(weight = 1f)
            .padding(horizontal = NotekeaDimensions.SpacingS)

        Column(modifier = textColumn) {
            Text(
                text = attached.name,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = stringResource(
                    Res.string.chat_attached_words,
                    kind,
                    attached.words.toString()
                ),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )

            if (attached.isCut) {
                Text(
                    text = stringResource(resource = Res.string.chat_attached_cut),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
        }

        NotekeaIconButton(
            icon = NotekeaIcons.Close,
            label = stringResource(resource = Res.string.chat_attached_remove),
            onClick = onRemove
        )
    }
}

@Composable
private fun ActionButton(
    label: StringResource,
    request: StringResource,
    onAsk: (request: String) -> Unit
) {
    val asked = stringResource(resource = request)

    NotekeaButton(
        text = stringResource(resource = label),
        onClick = { onAsk(asked) },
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
    AttachNote(text = text, isProblem = isProblem)
}

// A file still read: what it waits on, and × to stop it, since nothing is sent meanwhile.
@Composable
private fun ReadingLine(onStop: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.weight(weight = 1f)) {
            AttachNote(text = Res.string.chat_attach_reading, isProblem = false)
        }

        NotekeaIconButton(
            icon = NotekeaIcons.Close,
            label = stringResource(resource = Res.string.chat_attached_remove),
            onClick = onStop
        )
    }
}

@Composable
private fun AttachNote(text: StringResource, isProblem: Boolean) {
    val colors = MaterialTheme.colorScheme

    Text(
        text = stringResource(resource = text),
        modifier = Modifier.padding(bottom = NotekeaDimensions.SpacingXs),
        style = MaterialTheme.typography.bodySmall,
        color = if (isProblem) colors.error else colors.onSurfaceVariant
    )
}

/** Over the chat while a drag carrying files is over it: a dashed frame that says it takes them, and which kinds. */
@Composable
internal fun ChatDropZone(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(color = colors.primaryContainer.copy(alpha = WASH_ALPHA))
            .padding(all = NotekeaDimensions.SpacingM)
            .drawBehind {
                val dashes = floatArrayOf(DASH.toPx(), GAP.toPx())

                drawRoundRect(
                    color = colors.primary,
                    style = Stroke(
                        width = 2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(intervals = dashes)
                    ),
                    cornerRadius = CornerRadius(x = NotekeaDimensions.CardRadius.toPx())
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = NotekeaIcons.OtherFile,
                contentDescription = null,
                modifier = Modifier.size(size = NotekeaDimensions.IconSize * 2),
                tint = colors.primary
            )

            Text(
                text = stringResource(resource = Res.string.chat_drop_title),
                modifier = Modifier.padding(top = NotekeaDimensions.SpacingS),
                style = MaterialTheme.typography.titleMedium,
                color = colors.onSurface
            )

            Text(
                text = stringResource(resource = Res.string.chat_drop_formats),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
        }
    }
}

@Preview
@Composable
private fun ChatAttachedFilePreview() {
    NotekeaPreviewThemes {
        Column(modifier = Modifier.width(width = PREVIEW_WIDTH_DP.dp)) {
            ChatAttachedFile(
                attached = AttachedFile(
                    name = "AeroClean_Triptico.pdf",
                    text = "",
                    words = PREVIEW_WORDS,
                    isCut = false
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

@Preview
@Composable
private fun ChatDropZonePreview() {
    NotekeaPreviewThemes {
        Box(modifier = Modifier.width(width = PREVIEW_WIDTH_DP.dp)) { ChatDropZone() }
    }
}
