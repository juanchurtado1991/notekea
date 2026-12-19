package app.notekea.editor.presentation.view

import androidx.compose.foundation.border
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.domain.StringPatterns.NEW_LINE_CHAR
import app.notekea.core.presentation.designsystem.components.NotekeaIconButton
import app.notekea.core.presentation.designsystem.components.markdown.TextMarks
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.editor.domain.CardKind
import app.notekea.editor.domain.DeckBlock
import app.notekea.editor.domain.NoteCard
import app.notekea.editor.presentation.attachments.AttachmentMenu
import app.notekea.editor.presentation.attachments.AttachmentView
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.reading.ReadingView
import app.notekea.resources.Res
import app.notekea.resources.piece_edit_code
import app.notekea.resources.piece_edit_query
import org.jetbrains.compose.resources.stringResource

/** Study cards have a menu each. */
private val WITHOUT_BUTTON = setOf(CardKind.DECK, CardKind.DIVIDER)
private const val PREVIEW_TEXT = "```kotlin\nval servings = 6\n```"

/**
 * A [card] of the note, always drawn from its [text]: framed while [isSelected], with its button at its corner then
 * or under the pointer: Edit for code and a query, a file's menu, and none for a divider. Its last blank lines keep
 * their height.
 */
@Composable
internal fun EditorBlockCard(
    card: NoteCard,
    text: String,
    attachments: List<AttachmentView>,
    onIntent: (EditorIntent) -> Unit,
    marks: TextMarks?,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false
) {
    val interaction = remember { MutableInteractionSource() }
    val isHovered by interaction.collectIsHoveredAsState()
    val content = text.trimEnd()
    val blankLines = text.substring(startIndex = content.length).count { it == NEW_LINE_CHAR }

    val lineHeight = with(LocalDensity.current) {
        MaterialTheme.typography.bodyLarge.lineHeight.toDp()
    }

    val frame = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .padding(vertical = NotekeaDimensions.SpacingXs)
                .hoverable(interactionSource = interaction)
        ) {
            val framed = Modifier
                .border(
                    width = NotekeaDimensions.BorderWidth,
                    color = frame,
                    shape = MaterialTheme.shapes.medium
                )
                .padding(all = NotekeaDimensions.SpacingXs)

            val deck = remember(content, card.kind) {
                if (card.kind == CardKind.DECK) DeckBlock.of(text = content) else null
            }

            if (deck == null) {
                ReadingView(
                    text = content,
                    attachments = attachments,
                    onIntent = onIntent,
                    modifier = framed,
                    marks = marks,
                    isSelectable = false,
                    textStart = card.start
                )
            } else {
                EditorDeckCards(
                    deck = deck,
                    textStart = card.start,
                    onIntent = onIntent,
                    modifier = framed
                )
            }

            // Kept while it is not seen, or its open menu would close as the pointer moved into it.
            if (card.kind !in WITHOUT_BUTTON) {
                CardActions(
                    card = card,
                    attachments = attachments,
                    onIntent = onIntent,
                    modifier = Modifier
                        .align(alignment = Alignment.TopEnd)
                        .padding(all = NotekeaDimensions.SpacingS)
                        .alpha(alpha = if (isHovered || isSelected) 1f else 0f)
                )
            }
        }

        Spacer(modifier = Modifier.height(height = lineHeight * blankLines))
    }
}

@Composable
private fun CardActions(
    card: NoteCard,
    attachments: List<AttachmentView>,
    onIntent: (EditorIntent) -> Unit,
    modifier: Modifier
) {
    Surface(
        modifier = modifier.pointerHoverIcon(icon = PointerIcon.Hand),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        if (card.kind == CardKind.FILE) {
            AttachmentMenu(
                card = card,
                view = attachments.firstOrNull { it.embed.range.first == card.embed?.range?.first },
                onIntent = onIntent
            )
        } else {
            val label = if (card.kind == CardKind.QUERY) {
                Res.string.piece_edit_query
            } else {
                Res.string.piece_edit_code
            }

            NotekeaIconButton(
                icon = NotekeaIcons.Rename,
                label = stringResource(resource = label),
                onClick = { onIntent(EditorIntent.OnPieceEdit(range = card.range)) },
                takesFocus = false
            )
        }
    }
}

@Preview
@Composable
private fun EditorBlockCardPreview() {
    NotekeaPreviewThemes {
        EditorBlockCard(
            card = NoteCard(kind = CardKind.CODE, start = 0, end = PREVIEW_TEXT.length),
            text = PREVIEW_TEXT,
            attachments = emptyList(),
            onIntent = {},
            marks = null,
            isSelected = true
        )
    }
}
