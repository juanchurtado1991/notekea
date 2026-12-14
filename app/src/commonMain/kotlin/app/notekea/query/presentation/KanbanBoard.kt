package app.notekea.query.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.designsystem.components.NotekeaStatusPill
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaColors
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.core.presentation.readableDate
import app.notekea.query.domain.BoardCard
import app.notekea.query.domain.BoardColumn
import app.notekea.resources.Res
import app.notekea.resources.kanban_new_note
import app.notekea.resources.kanban_no_value
import app.notekea.resources.tree_untitled_note
import org.jetbrains.compose.resources.stringResource

private const val COLUMN_WIDTH_DP = 240
private const val DRAGGED_ALPHA = 0.85f
private const val DRAGGED_Z = 1f
private const val TAG_MARK = "#"
private const val DROP_ALPHA = 0.08f

/**
 * The Kanban board (design C, 2026-12-14): a column per value of the grouped property, its notes as cards, each column
 * with how many and New note. A card opens its note, and dragged onto another column gives its note that value.
 */
@Composable
internal fun KanbanBoard(
    columns: List<BoardColumn>,
    statuses: List<String>,
    isStatus: Boolean,
    onIntent: (QueryIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    // Where each column is, by its place on the board, to find the one a card is dropped on.
    val places = remember { mutableStateMapOf<Int, Rect>() }
    var over by remember { mutableStateOf<Int?>(value = null) }

    val drop = { path: RelativePath, from: Int, at: Offset ->
        val target = places.entries.firstOrNull { it.value.contains(offset = at) }?.key
        over = null
        if (target != null && target != from) onIntent(QueryIntent.OnCardMove(path = path, value = columns[target].value))
    }

    Row(
        modifier = modifier
            .horizontalScroll(state = rememberScrollState())
            .padding(all = NotekeaDimensions.SpacingM),
        horizontalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingM)
    ) {
        columns.forEachIndexed { index, column ->
            // The status's color by its place among the person's statuses, as its pill shows elsewhere.
            val colorAt = if (isStatus) statuses.indexOf(column.value) else index

            ColumnView(
                column = column,
                color = if (column.value == null) NotekeaColors.statusAt(index = -1) else NotekeaColors.statusAt(colorAt),
                isDropTarget = over == index,
                onPlaced = { places[index] = it },
                onDrag = { at -> over = places.entries.firstOrNull { it.value.contains(offset = at) }?.key },
                onDrop = { path, at -> drop(path, index, at) },
                onIntent = onIntent
            )
        }
    }
}

@Composable
private fun ColumnView(
    column: BoardColumn,
    color: androidx.compose.ui.graphics.Color,
    isDropTarget: Boolean,
    onPlaced: (Rect) -> Unit,
    onDrag: (Offset) -> Unit,
    onDrop: (RelativePath, Offset) -> Unit,
    onIntent: (QueryIntent) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val untitled = stringResource(resource = Res.string.tree_untitled_note)
    val fill = if (isDropTarget) colors.primary.copy(alpha = DROP_ALPHA) else colors.surfaceContainerLow

    Column(
        modifier = Modifier
            .width(width = COLUMN_WIDTH_DP.dp)
            .fillMaxHeight()
            .onGloballyPositioned { onPlaced(it.boundsInRoot()) }
            .background(color = fill, shape = MaterialTheme.shapes.medium)
            .padding(all = NotekeaDimensions.SpacingS),
        verticalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingS)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingS),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NotekeaStatusPill(
                text = column.value ?: stringResource(resource = Res.string.kanban_no_value),
                color = color
            )

            Text(
                text = column.cards.size.toString(),
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant
            )
        }

        Column(
            modifier = Modifier.verticalScroll(state = rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingS)
        ) {
            column.cards.forEach { card ->
                CardView(card = card, onDrag = onDrag, onDrop = onDrop, onIntent = onIntent)
            }

            NewNote(onClick = { onIntent(QueryIntent.OnCardAdd(value = column.value, name = untitled)) })
        }
    }
}

/** A note as a card: its name, its due date and tags; a click opens it, a drag moves it. */
@Composable
private fun CardView(
    card: BoardCard,
    onDrag: (Offset) -> Unit,
    onDrop: (RelativePath, Offset) -> Unit,
    onIntent: (QueryIntent) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var origin by remember { mutableStateOf(value = Offset.Zero) }
    var moved by remember { mutableStateOf<Offset?>(value = null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .zIndex(zIndex = if (moved != null) DRAGGED_Z else 0f)
            .graphicsLayer {
                translationX = moved?.x ?: 0f
                translationY = moved?.y ?: 0f
            }
            .alpha(alpha = if (moved != null) DRAGGED_ALPHA else 1f)
            .onGloballyPositioned { origin = it.boundsInRoot().topLeft }
            .clip(shape = MaterialTheme.shapes.small)
            .background(color = colors.surfaceContainerHigh)
            .border(
                width = NotekeaDimensions.BorderWidth,
                color = colors.outlineVariant,
                shape = MaterialTheme.shapes.small
            )
            .pointerInput(card.path) {
                var start = Offset.Zero
                detectDragGestures(
                    onDragStart = {
                        start = origin + it
                        moved = Offset.Zero
                    },
                    onDrag = { change, amount ->
                        change.consume()
                        moved = (moved ?: Offset.Zero) + amount
                        onDrag(start + (moved ?: Offset.Zero))
                    },
                    onDragEnd = {
                        val at = start + (moved ?: Offset.Zero)
                        moved = null
                        onDrop(card.path, at)
                    },
                    onDragCancel = { moved = null }
                )
            }
            .clickable(role = Role.Button) { onIntent(QueryIntent.OnNoteOpen(path = card.path)) }
            .padding(all = NotekeaDimensions.SpacingS),
        verticalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingXs)
    ) {
        Text(
            text = card.path.nameWithoutExtension,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        val hasDetails = card.due != null || card.tags.isNotEmpty()
        if (hasDetails) CardDetails(card = card)
    }
}

@Composable
private fun CardDetails(card: BoardCard) {
    val colors = MaterialTheme.colorScheme

    Row(
        horizontalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingS),
        verticalAlignment = Alignment.CenterVertically
    ) {
        card.due?.let { due ->
            Icon(
                imageVector = NotekeaIcons.PropertyDate,
                contentDescription = null,
                modifier = Modifier.size(size = NotekeaDimensions.BadgeIconSize),
                tint = colors.onSurfaceVariant
            )

            Text(
                text = readableDate(date = due, withYear = false),
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant
            )
        }

        card.tags.forEach { tag ->
            Text(
                text = TAG_MARK + tag,
                style = MaterialTheme.typography.labelSmall,
                color = colors.primary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun NewNote(onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = Modifier
            .clip(shape = MaterialTheme.shapes.small)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(all = NotekeaDimensions.SpacingXs),
        horizontalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingXs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = NotekeaIcons.AddRow,
            contentDescription = null,
            modifier = Modifier.size(size = NotekeaDimensions.BadgeIconSize),
            tint = colors.onSurfaceVariant
        )

        Text(
            text = stringResource(resource = Res.string.kanban_new_note),
            style = MaterialTheme.typography.labelMedium,
            color = colors.onSurfaceVariant
        )
    }
}

@Preview
@Composable
private fun KanbanBoardPreview() {
    NotekeaPreviewThemes {
        KanbanBoard(
            columns = listOf(
                BoardColumn(value = "TODO", cards = listOf(BoardCard(path = RelativePath(value = "Ideas.md")))),
                BoardColumn(value = "DONE", cards = emptyList())
            ),
            statuses = listOf("TODO", "IN PROGRESS", "DONE"),
            isStatus = true,
            onIntent = {}
        )
    }
}
