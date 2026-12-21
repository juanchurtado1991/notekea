package app.notekea.query.presentation.kanban

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.designsystem.components.NotekeaStatusPill
import app.notekea.core.presentation.designsystem.components.layout.NotekeaHorizontalScrollbar
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaColors
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.query.domain.BoardCard
import app.notekea.query.domain.BoardColumn
import app.notekea.query.presentation.model.QueryIntent
import app.notekea.resources.Res
import app.notekea.resources.kanban_new_note
import app.notekea.resources.tree_untitled_note
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

private const val COLUMN_WIDTH_DP = 240
private const val DROP_ALPHA = 0.08f
private const val LIFTED_Z = 1f
private const val LIFTED_DP = 8
private const val EDGE_DP = 64
private const val EDGE_STEP_PX = 24f
private const val EDGE_TICK_MILLIS = 16L

/**
 * The Kanban board: a column per value of the grouped property, its notes as cards, each column
 * with how many and New note, scrolled sideways when they do not fit. A card opens its note; dragged, it floats above
 * every column, the board scrolls when it nears an edge, and dropped on another column its note gets that value.
 */
@Composable
internal fun KanbanBoard(
    columns: List<BoardColumn>,
    statuses: List<String>,
    isStatus: Boolean,
    onIntent: (QueryIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    val drag = remember { KanbanDrag() }
    val scroll = rememberScrollState()
    var area by remember { mutableStateOf(value = Rect.Zero) }

    EdgeScroll(drag = drag, area = area, scroll = scroll)

    Box(modifier = modifier.onGloballyPositioned { area = it.boundsInRoot() }) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .weight(weight = 1f)
                    .horizontalScroll(state = scroll)
                    .padding(all = NotekeaDimensions.SpacingM),
                horizontalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingM)
            ) {
                columns.forEachIndexed { index, column ->
                    key(column.value) {
                        // The status's color by its place among the person's statuses, as its pill shows elsewhere.
                        val colorAt = if (isStatus) statuses.indexOf(column.value) else index

                        ColumnView(
                            column = column,
                            index = index,
                            color = NotekeaColors.statusAt(index = colorAt),
                            drag = drag,
                            onDrop = { path, target ->
                                columns.getOrNull(index = target)?.let {
                                    onIntent(QueryIntent.OnCardMove(path, it.value))
                                }
                            },
                            onIntent = onIntent
                        )
                    }
                }
            }

            NotekeaHorizontalScrollbar(
                state = scroll,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Lifted(drag = drag, area = area)
    }
}

/** While a card is dragged near the board's left or right edge, the board scrolls that way. */
@Composable
private fun EdgeScroll(drag: KanbanDrag, area: Rect, scroll: ScrollState) {
    val edge = with(LocalDensity.current) { EDGE_DP.dp.toPx() }
    val isDragging = drag.card != null

    LaunchedEffect(isDragging, area) {
        while (isDragging) {
            val x = drag.at.x

            val step = when {
                x > area.right - edge -> EDGE_STEP_PX
                x < area.left + edge -> -EDGE_STEP_PX
                else -> 0f
            }

            if (step != 0f) scroll.scrollBy(value = step)
            delay(timeMillis = EDGE_TICK_MILLIS)
        }
    }
}

/** The card being dragged, where the pointer holds it, above every column. */
@Composable
private fun Lifted(drag: KanbanDrag, area: Rect) {
    val card = drag.card ?: return
    val width = with(LocalDensity.current) { drag.size.width.toDp() }
    val topLeft = drag.at - drag.grab - area.topLeft

    CardBody(
        card = card,
        onChange = {},
        modifier = Modifier
            .zIndex(zIndex = LIFTED_Z)
            .offset {
                IntOffset(
                    x = topLeft.x.roundToInt(),
                    y = topLeft.y.roundToInt()
                )
            }
            .width(width = width)
            .shadow(elevation = LIFTED_DP.dp, shape = MaterialTheme.shapes.small)
    )
}

@Composable
private fun ColumnView(
    column: BoardColumn,
    index: Int,
    color: Color,
    drag: KanbanDrag,
    onDrop: (RelativePath, Int) -> Unit,
    onIntent: (QueryIntent) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val untitled = stringResource(resource = Res.string.tree_untitled_note)
    val isTarget = drag.over == index && drag.from != index
    val fill = if (isTarget) colors.primary.copy(alpha = DROP_ALPHA) else colors.surfaceContainerLow

    Column(
        modifier = Modifier
            .width(width = COLUMN_WIDTH_DP.dp)
            .fillMaxHeight()
            .onGloballyPositioned { drag.places[index] = it.boundsInRoot() }
            .background(color = fill, shape = MaterialTheme.shapes.medium)
            .padding(all = NotekeaDimensions.SpacingS),
        verticalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingS)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingS),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NotekeaStatusPill(text = column.value, color = color)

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
                key(card.path) {
                    KanbanCard(
                        card = card,
                        column = index,
                        drag = drag,
                        onDrop = { target -> onDrop(card.path, target) },
                        onOpen = { onIntent(QueryIntent.OnNoteOpen(path = card.path)) },
                        onChange = {
                            onIntent(QueryIntent.OnCellChange(path = card.path, property = it))
                        }
                    )
                }
            }

            NewNote(onClick = {
                onIntent(QueryIntent.OnCardAdd(value = column.value, name = untitled))
            })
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
            .pointerHoverIcon(icon = PointerIcon.Hand)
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
                BoardColumn(
                    value = "TODO",
                    cards = listOf(BoardCard(path = RelativePath(value = "Ideas.md")))
                ),
                BoardColumn(value = "DONE", cards = emptyList())
            ),
            statuses = listOf("TODO", "IN PROGRESS", "DONE"),
            isStatus = true,
            onIntent = {}
        )
    }
}
