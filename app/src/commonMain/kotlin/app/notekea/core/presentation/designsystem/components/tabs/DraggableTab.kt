package app.notekea.core.presentation.designsystem.components.tabs

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import app.notekea.core.presentation.designsystem.components.focusBorder
import app.notekea.core.presentation.designsystem.components.menus.NotekeaContextMenuArea
import app.notekea.core.presentation.designsystem.components.menus.NotekeaMenuItem
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.core.presentation.designsystem.theme.motionTween
import app.notekea.core.presentation.platform.onMiddleClick
import kotlin.math.roundToInt

private const val ACCENT_LINE_DP = 2
private const val HOVER_ALPHA = 0.5f
private const val SEPARATOR_HEIGHT_DP = 16
private const val TAB_HEIGHT_DP = 30
private const val TAB_MIN_WIDTH_DP = 96
private const val TAB_RADIUS_DP = 8

/** The tab at [index] with its menu, drawn where the drag in [targets] puts it, above the others while dragged. */
@Composable
internal fun DraggableTab(
    tab: NotekeaTabStripItem,
    index: Int,
    isSelected: Boolean,
    isActive: Boolean,
    hasSeparator: Boolean,
    closeLabel: String,
    targets: TabDropTargets,
    sections: List<List<NotekeaMenuItem>>,
    onSelect: () -> Unit,
    onClose: () -> Unit,
    onDrag: (start: Offset) -> Unit,
    onRelease: () -> Unit,
    drag: TabDrag?
) {
    val offset = tabOffset(index, targets, drag)

    NotekeaContextMenuArea(
        sections,
        Modifier
            .zIndex(zIndex = if (drag?.index == index) 1f else 0f)
            .onGloballyPositioned { targets.places[index] = it.boundsInWindow() },
        takesFocus = false
    ) {
        StripTab(
            tab,
            isSelected,
            isActive,
            hasSeparator,
            closeLabel,
            offset,
            onSelect,
            onClose,
            onDrag,
            { travel -> targets.drag?.travel = travel },
            onRelease,
            { targets.drag = null }
        )
    }
}

/**
 * Where the tab at [index] is drawn while a tab is dragged: the dragged one where [TabDropTargets.offsetOf] puts it,
 * the others sliding aside to open its place.
 */
@Composable
private fun tabOffset(index: Int, targets: TabDropTargets, drag: TabDrag?): () -> Offset {
    val isDragged = drag?.index == index

    val shiftTarget = if (drag == null || isDragged) {
        0f
    } else {
        targets.shiftOf(index, drag)
    }

    val shift by animateFloatAsState(
        shiftTarget,
        motionTween(NotekeaDimensions.MOTION_SHORT_MILLIS)
    )

    return {
        when {
            drag == null -> Offset.Zero
            isDragged -> targets.offsetOf(drag)
            else -> Offset(shift, 0f)
        }
    }
}

/**
 * One tab: on the surface with rounded top corners while [isSelected], topped by the brand's blue if its pane
 * [isActive]; a faint fill while hovered; a thin end line ([hasSeparator]) beside no selected tab. A click leaves the
 * keyboard where it was; the selected tab is a focus stop of its own, for its menu's keys.
 */
@Composable
private fun StripTab(
    tab: NotekeaTabStripItem,
    isSelected: Boolean,
    isActive: Boolean,
    hasSeparator: Boolean,
    closeLabel: String,
    offset: () -> Offset,
    onSelect: () -> Unit,
    onClose: () -> Unit,
    onDrag: (start: Offset) -> Unit,
    onMove: (travel: Offset) -> Unit,
    onRelease: () -> Unit,
    onCancel: () -> Unit
) {
    var place by remember { mutableStateOf<LayoutCoordinates?>(null) }

    val hover = remember { MutableInteractionSource() }

    val isHovered by hover.collectIsHoveredAsState()

    val shape = RoundedCornerShape(TAB_RADIUS_DP.dp, TAB_RADIUS_DP.dp)

    fun startDrag(start: Offset) {
        onSelect()
        onDrag(start)
    }

    Row(
        Modifier
            .height(height = TAB_HEIGHT_DP.dp)
            .widthIn(min = TAB_MIN_WIDTH_DP.dp)
            .offset {
                offset().let {
                    IntOffset(
                        it.x.roundToInt(),
                        it.y.roundToInt()
                    )
                }
            }.onGloballyPositioned { place = it }
            .focusStop(isSelected = isSelected, shape = shape)
            .clip(shape = shape)
            .background(
                color = tabColor(isSelected, isHovered)
            ).accentLine(isShown = isSelected && isActive)
            .hoverable(interactionSource = hover)
            .semantics { selected = isSelected }
            .onMiddleClick(onClick = onClose)
            .tabDrag(
                start = { pressed ->
                    place?.localToWindow(pressed) ?: Offset.Zero
                },
                onStart = { startDrag(it) },
                onMove = onMove,
                onRelease = onRelease,
                onCancel = onCancel
            ).focusProperties { canFocus = false }
            .clickable(role = Role.Tab, onClick = onSelect),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NotekeaTabLabel(
            tab,
            TabLook(isSelected, isActive, isHovered),
            closeLabel,
            onClose
        )

        Separator(hasSeparator && !isHovered)
    }
}

/** The accent's line along the tab's top edge, which the tab's shape rounds at its corners. */
@Composable
private fun Modifier.accentLine(isShown: Boolean): Modifier {
    if (!isShown) return this

    val accent = MaterialTheme.colorScheme.primary

    return drawBehind {
        drawRect(
            accent,
            size = Size(
                size.width,
                ACCENT_LINE_DP.dp.toPx()
            )
        )
    }
}

/** Only the selected tab is a focus stop, with the border every focus stop shows. */
@Composable
private fun Modifier.focusStop(
    isSelected: Boolean,
    shape: Shape
): Modifier = focusBorder(color = MaterialTheme.colorScheme.primary, shape = shape)
    .focusProperties { canFocus = isSelected }
    .focusable()

/** The selected tab's surface, a faint fill under the pointer, or nothing. */
@Composable
private fun tabColor(isSelected: Boolean, isHovered: Boolean): Color = when {
    isSelected -> {
        MaterialTheme.colorScheme.surface
    }

    isHovered -> {
        MaterialTheme.colorScheme.surfaceVariant.copy(HOVER_ALPHA)
    }

    else -> {
        Color.Transparent
    }
}

/** The thin line between two quiet tabs. */
@Composable
private fun Separator(isShown: Boolean) {
    Box(
        Modifier
            .width(width = NotekeaDimensions.BorderWidth)
            .height(height = SEPARATOR_HEIGHT_DP.dp)
            .background(
                if (isShown) MaterialTheme.colorScheme.outline else Color.Transparent
            )
    )
}

/**
 * A tab dragged reports where the press was in the window ([start], measured from where the tab is laid out, because
 * the strip clips a tab dragged out of it), how far it went ([onMove]) and when it is let go ([onRelease]) or the drag
 * is cancelled ([onCancel]). The drag outlives recompositions, so it reads the latest callbacks.
 */
@Composable
private fun Modifier.tabDrag(
    start: (pressed: Offset) -> Offset,
    onStart: (Offset) -> Unit,
    onMove: (Offset) -> Unit,
    onRelease: () -> Unit,
    onCancel: () -> Unit
): Modifier {
    val currentStart by rememberUpdatedState(start)
    val currentOnStart by rememberUpdatedState(onStart)
    val currentOnMove by rememberUpdatedState(onMove)
    val currentOnRelease by rememberUpdatedState(onRelease)
    val currentOnCancel by rememberUpdatedState(onCancel)

    return pointerInput(Unit) {
        var moved = Offset.Zero

        fun startDrag(pressed: Offset) {
            moved = Offset.Zero
            currentOnStart(currentStart(pressed))
        }

        detectDragGestures(
            { startDrag(it) },
            { currentOnRelease() },
            { currentOnCancel() }
        ) { change, amount ->
            change.consume()
            moved += amount
            currentOnMove(moved)
        }
    }
}

@Preview
@Composable
private fun DraggableTabPreview() {
    NotekeaPreviewThemes {
        DraggableTab(
            NotekeaTabStripItem(
                PREVIEW_KEY,
                PREVIEW_LABEL,
                NotekeaIcons.Note
            ),
            0,
            true,
            true,
            false,
            PREVIEW_CLOSE,
            TabDropTargets(),
            emptyList(),
            {},
            {},
            {},
            {},
            null
        )
    }
}

private const val PREVIEW_CLOSE = "Close tab"
private const val PREVIEW_KEY = "a"
private const val PREVIEW_LABEL = "Pricing ideas"
