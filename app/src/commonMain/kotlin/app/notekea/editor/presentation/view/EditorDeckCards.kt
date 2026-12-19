package app.notekea.editor.presentation.view

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.presentation.designsystem.components.menus.NotekeaMenuButton
import app.notekea.core.presentation.designsystem.components.menus.NotekeaMenuItem
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.editor.domain.DeckBlock
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.resources.Res
import app.notekea.resources.card_menu_remove
import app.notekea.resources.deck_card_edit
import app.notekea.resources.deck_card_menu
import app.notekea.resources.deck_card_new
import org.jetbrains.compose.resources.stringResource

private const val COLUMNS = 2
private const val PREVIEW_CARDS =
    "What does KSP generate?::A serializer per DTO\n\nWhich formats?::JSON, YAML and Proto3"

/**
 * The study cards of a deck's block, [textStart] characters into the note, two to a row, each its question over its
 * answer: a click on one edits it in its dialog, and its menu adds another or takes it out of the note.
 */
@Composable
internal fun EditorDeckCards(
    deck: DeckBlock,
    textStart: Int,
    onIntent: (EditorIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingS)
    ) {
        deck
            .cards
            .chunked(size = COLUMNS)
            .forEach { row ->
                Row(
                    modifier = Modifier.height(intrinsicSize = IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingS)
                ) {
                    row.forEach {
                        DeckCard(
                            card = it,
                            textStart = textStart,
                            onIntent = onIntent,
                            modifier = Modifier.weight(weight = 1f).fillMaxHeight()
                        )
                    }

                    // A last card alone keeps a card's width.
                    repeat(times = COLUMNS - row.size) {
                        Spacer(modifier = Modifier.weight(weight = 1f))
                    }
                }
            }
    }
}

@Composable
private fun DeckCard(
    card: DeckBlock.PlacedCard,
    textStart: Int,
    onIntent: (EditorIntent) -> Unit,
    modifier: Modifier
) {
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val isHovered by interaction.collectIsHoveredAsState()
    val edit = EditorIntent.OnCardEdit(range = card.line.movedBy(offset = textStart))

    Column(
        modifier = modifier
            .clip(shape = MaterialTheme.shapes.medium)
            .background(color = colors.surfaceVariant)
            .hoverable(interactionSource = interaction)
            .clickable(
                role = Role.Button,
                onClick = { onIntent(edit) }
            )
            .pointerHoverIcon(icon = PointerIcon.Hand)
            .padding(all = NotekeaDimensions.SpacingM),
        verticalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingS)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingS)) {
            Text(
                text = card.card.question,
                modifier = Modifier.weight(weight = 1f),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface
            )

            DeckCardMenu(
                edit = edit,
                whole = card.whole.movedBy(offset = textStart),
                onIntent = onIntent,
                // Kept while it is not seen, as a file's menu is.
                modifier = Modifier.alpha(alpha = if (isHovered) 1f else 0f)
            )
        }

        HorizontalDivider(color = colors.outlineVariant)

        Text(
            text = card.card.answer,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant
        )
    }
}

private fun IntRange.movedBy(offset: Int): IntRange = first + offset..last + offset

/** Edit, a new card, and take this one, at [whole] of the note, out of it. */
@Composable
private fun DeckCardMenu(
    edit: EditorIntent,
    whole: IntRange,
    onIntent: (EditorIntent) -> Unit,
    modifier: Modifier
) {
    Box(modifier = modifier) {
        NotekeaMenuButton(
            icon = NotekeaIcons.More,
            label = stringResource(resource = Res.string.deck_card_menu),
            sections = listOf(
                listOf(
                    NotekeaMenuItem(
                        label = stringResource(resource = Res.string.deck_card_edit),
                        onClick = { onIntent(edit) },
                        icon = NotekeaIcons.Rename
                    ),
                    NotekeaMenuItem(
                        label = stringResource(resource = Res.string.deck_card_new),
                        onClick = { onIntent(EditorIntent.OnCardOpen) },
                        icon = NotekeaIcons.Study
                    )
                ),
                listOf(
                    NotekeaMenuItem(
                        label = stringResource(resource = Res.string.card_menu_remove),
                        onClick = { onIntent(EditorIntent.OnCardRemove(range = whole)) },
                        icon = NotekeaIcons.Delete
                    )
                )
            ),
            takesFocus = false
        )
    }
}

@Preview
@Composable
private fun EditorDeckCardsPreview() {
    NotekeaPreviewThemes {
        DeckBlock.of(text = PREVIEW_CARDS)?.let {
            EditorDeckCards(deck = it, textStart = 0, onIntent = {})
        }
    }
}
