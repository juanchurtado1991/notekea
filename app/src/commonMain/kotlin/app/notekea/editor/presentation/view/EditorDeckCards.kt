package app.notekea.editor.presentation.view

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.editor.domain.DeckBlock

private const val COLUMNS = 2
private const val PREVIEW_CARDS =
    "What does KSP generate?::A serializer per DTO\n\nWhich formats?::JSON, YAML and Proto3"

/**
 * The study cards of a deck's block, two to a row, each its question over its answer; a click on one puts the
 * cursor at the start of its line ([onCardClick], how far into the block), to edit it as text.
 */
@Composable
internal fun EditorDeckCards(
    deck: DeckBlock,
    onCardClick: (start: Int) -> Unit,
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
                            onClick = { onCardClick(it.start) },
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
private fun DeckCard(card: DeckBlock.PlacedCard, onClick: () -> Unit, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme

    Column(
        modifier = modifier
            .clip(shape = MaterialTheme.shapes.medium)
            .background(color = colors.surfaceVariant)
            .clickable(role = Role.Button, onClick = onClick)
            .pointerHoverIcon(icon = PointerIcon.Text)
            .padding(all = NotekeaDimensions.SpacingM),
        verticalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingS)
    ) {
        Text(
            text = card.card.question,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            color = colors.onSurface
        )

        HorizontalDivider(color = colors.outlineVariant)

        Text(
            text = card.card.answer,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant
        )
    }
}

@Preview
@Composable
private fun EditorDeckCardsPreview() {
    NotekeaPreviewThemes {
        DeckBlock.of(text = PREVIEW_CARDS)?.let { EditorDeckCards(deck = it, onCardClick = {}) }
    }
}
