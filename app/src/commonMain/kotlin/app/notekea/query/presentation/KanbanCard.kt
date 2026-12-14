package app.notekea.query.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.frontmatter.KnownProperty
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.core.notes.presentation.PropertyValueEditor
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.query.domain.BoardCard

private const val LEFT_ALPHA = 0.35f
private const val KEY_WIDTH_DP = 64
private const val ITEM_WIDTH_DP = 120
private const val TAG_MARK = "#"
private const val PREVIEW_DAY = 20
private const val PREVIEW_MONTH = 12
private const val PREVIEW_YEAR = 2026

/**
 * A note on the board in column [column]: a click opens it; a drag hands it to [drag], which draws it above the board
 * while it stays faint in its place, and [onDrop] gets the column it is dropped on. A value changed goes to [onChange].
 */
@Composable
internal fun KanbanCard(
    card: BoardCard,
    column: Int,
    drag: KanbanDrag,
    onDrop: (Int) -> Unit,
    onOpen: () -> Unit,
    onChange: (NoteProperty) -> Unit
) {
    var place by remember { mutableStateOf<LayoutCoordinates?>(value = null) }
    val drop by rememberUpdatedState(newValue = onDrop)
    val isLeft = drag.card?.path == card.path

    CardBody(
        card = card,
        onChange = onChange,
        modifier = Modifier
            .alpha(alpha = if (isLeft) LEFT_ALPHA else 1f)
            .onGloballyPositioned { place = it }
            .pointerInput(card, column) {
                cardDrags(
                    card = card,
                    column = column,
                    drag = drag,
                    place = { place },
                    onDrop = { drop(it) }
                )
            }
            .clickable(role = Role.Button, onClick = onOpen)
            .pointerHoverIcon(icon = PointerIcon.Hand)
    )
}

// The card's drags, handed to [drag]: [place] is where the card is now, read as each drag starts.
private suspend fun PointerInputScope.cardDrags(
    card: BoardCard,
    column: Int,
    drag: KanbanDrag,
    place: () -> LayoutCoordinates?,
    onDrop: (Int) -> Unit
) {
    fun started(grab: Offset) {
        val topLeft = place()?.boundsInRoot()?.topLeft ?: Offset.Zero

        drag.start(
            card = card,
            from = column,
            grab = grab,
            size = size,
            at = topLeft + grab
        )
    }

    fun moved(change: PointerInputChange, amount: Offset) {
        change.consume()
        drag.move(by = amount)
    }

    fun ended() {
        val target = drag.end()
        if (target != null) onDrop(target)
    }

    detectDragGestures(
        onDragStart = { started(grab = it) },
        onDrag = { change, amount -> moved(change = change, amount = amount) },
        onDragEnd = { ended() },
        onDragCancel = { drag.end() }
    )
}

/** What a card shows (design B, 2026-12-14): the note's name, its properties one per line, editable there, and tags. */
@Composable
internal fun CardBody(
    card: BoardCard,
    onChange: (NoteProperty) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape = MaterialTheme.shapes.small)
            .background(color = colors.surfaceContainerHigh)
            .border(
                width = NotekeaDimensions.BorderWidth,
                color = colors.outlineVariant,
                shape = MaterialTheme.shapes.small
            )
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

        card.properties.forEach { property ->
            PropertyLine(property = property, onChange = onChange)
        }

        if (card.tags.isNotEmpty()) Tags(tags = card.tags)
    }
}

/** A property: its type's icon and name, muted, then its value, changed in place. */
@Composable
private fun PropertyLine(property: NoteProperty, onChange: (NoteProperty) -> Unit) {
    val colors = MaterialTheme.colorScheme

    Row(
        horizontalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingXs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = iconOf(property = property),
            contentDescription = null,
            modifier = Modifier.size(size = NotekeaDimensions.BadgeIconSize),
            tint = colors.onSurfaceVariant
        )

        Text(
            text = property.key,
            modifier = Modifier.width(width = KEY_WIDTH_DP.dp),
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        PropertyValueEditor(
            property = property,
            change = { onChange(property.copy(value = it)) },
            today = null,
            itemFieldWidth = ITEM_WIDTH_DP.dp
        )
    }
}

@Composable
private fun Tags(tags: List<String>) {
    Row(horizontalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingS)) {
        tags.forEach { tag ->
            Text(
                text = TAG_MARK + tag,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1
            )
        }
    }
}

private fun iconOf(property: NoteProperty): ImageVector = when {
    KnownProperty.isStatus(key = property.key) -> NotekeaIcons.PropertyStatus
    property.value is PropertyValue.Date -> NotekeaIcons.PropertyDate
    property.value is PropertyValue.Number -> NotekeaIcons.PropertyNumber
    property.value is PropertyValue.Items -> NotekeaIcons.PropertyList
    else -> NotekeaIcons.PropertyText
}

@Preview
@Composable
private fun CardBodyPreview() {
    NotekeaPreviewThemes {
        CardBody(
            card = BoardCard(
                path = RelativePath(value = "Plan the trip.md"),
                properties = listOf(
                    NoteProperty(
                        key = KnownProperty.DUE.key,
                        value = PropertyValue.Date(
                            date = CalendarDate(
                                year = PREVIEW_YEAR,
                                month = PREVIEW_MONTH,
                                day = PREVIEW_DAY
                            )
                        )
                    ),
                    NoteProperty(
                        key = "assignee",
                        value = PropertyValue.Text(text = "Juan")
                    )
                ),
                tags = listOf("travel")
            ),
            onChange = {}
        )
    }
}

@Preview
@Composable
private fun KanbanCardPreview() {
    NotekeaPreviewThemes {
        KanbanCard(
            card = BoardCard(path = RelativePath(value = "Read Dune.md"), tags = listOf("books")),
            column = 0,
            drag = remember { KanbanDrag() },
            onDrop = {},
            onOpen = {},
            onChange = {}
        )
    }
}
