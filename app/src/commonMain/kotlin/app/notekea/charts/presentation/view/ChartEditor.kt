package app.notekea.charts.presentation.view

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.toSize
import app.notekea.charts.domain.Chart
import app.notekea.charts.domain.ChartEdit
import app.notekea.charts.domain.ChartShape
import app.notekea.core.platform.domain.Shortcut
import app.notekea.core.platform.domain.ShortcutKey
import app.notekea.core.platform.domain.ShortcutModifier
import app.notekea.core.presentation.TestTags
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.platform.WindowShortcut
import app.notekea.resources.Res
import app.notekea.resources.chart_hint
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

/**
 * A chart's editor, Lucidchart-like: the canvas ([ChartCanvas]) with its keys ([ChartKeys]), and floating over it the
 * shapes on the left, added at the middle of the view with a click, and the bar at the top left ([ChartToolbar]).
 * The chart is drawn under both and clipped to the editor: panned past its edges, it never paints over them.
 */
@Composable
fun ChartEditor(
    chart: Chart,
    actions: ChartEditorActions,
    description: String,
    modifier: Modifier = Modifier
) {
    val current by rememberUpdatedState(newValue = chart)

    val editing = remember {
        ChartEditing(chart = { current })
    }

    var size by remember { mutableStateOf(value = Size.Zero) }
    var origin by remember { mutableStateOf(value = Offset.Zero) }
    val focus = remember { FocusRequester() }

    val boxes = editing
        .chosen
        .filter {
            chart.nodeOf(id = it) != null
        }
        .toSet()

    val keys = ChartKeys(editing = editing, actions = actions)

    var isFocused by remember { mutableStateOf(value = false) }

    // The keys work as soon as the chart opens, before anything in it is pressed.
    LaunchedEffect(focus) { focus.requestFocus() }

    // Ctrl (Cmd) with D is also the window's Today: while the chart has the keys, it duplicates instead.
    if (isFocused && editing.writing == null) {
        DUPLICATE_KEYS.forEach { WindowShortcut(shortcut = it, onTrigger = keys::duplicate) }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .background(color = MaterialTheme.colorScheme.surface)
            .onSizeChanged { size = it.toSize() }
            .onGloballyPositioned { origin = it.positionInRoot() }
            .onFocusChanged { isFocused = it.hasFocus }
            .keyed(focus = focus, keys = keys)
    ) {
        ChartCanvas(
            chart = chart,
            editing = editing,
            onEdit = actions.onEdit,
            onDragEnd = actions.onDragEnd,
            description = description,
            modifier = Modifier.fillMaxSize()
        )

        ChartWords(chart = chart, editing = editing, onEdit = actions.onEdit)

        ChartPalette(
            onShape = { shape ->
                editing.middleOf(size = size)?.let { add(shape, it, actions.onEdit) }
            },
            onDrag = { shape, at ->
                dragged(
                    shape = shape,
                    at = at?.minus(origin),
                    editing = editing,
                    size = size,
                    onEdit = actions.onEdit
                )
            },
            modifier = Modifier
                .align(alignment = Alignment.CenterStart)
                .padding(start = NotekeaDimensions.SpacingM)
                .testTag(tag = TestTags.CHART_SHAPES)
        )

        ChartBar(
            chart = chart,
            boxes = boxes,
            actions = actions,
            keys = keys,
            modifier = Modifier.align(alignment = Alignment.TopStart)
        )

        ChartHint(modifier = Modifier.align(alignment = Alignment.BottomCenter))
    }
}

// The bar at the top left: Undo, Redo, and the chosen boxes' color, shape, Duplicate and Delete.
@Composable
private fun ChartBar(
    chart: Chart,
    boxes: Set<String>,
    actions: ChartEditorActions,
    keys: ChartKeys,
    modifier: Modifier = Modifier
) {
    ChartToolbar(
        isChoosing = boxes.isNotEmpty(),
        painted = paintedOf(chart = chart, boxes = boxes),
        onUndo = actions.onUndo,
        onRedo = actions.onRedo,
        onPaint = { actions.onEdit(ChartEdit.Paint(ids = boxes, color = it)) },
        onReshape = { actions.onEdit(ChartEdit.Reshape(ids = boxes, shape = it)) },
        onDuplicate = keys::duplicate,
        onDelete = keys::delete,
        modifier = modifier
            .padding(all = NotekeaDimensions.SpacingM)
            .testTag(tag = TestTags.CHART_BAR)
    )
}

@Composable
private fun ChartHint(modifier: Modifier = Modifier) {
    Text(
        text = stringResource(resource = Res.string.chart_hint),
        modifier = modifier.padding(all = NotekeaDimensions.SpacingS),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

// Duplicate's keys, as the chart's other keys take them: with Ctrl or with Cmd.
private val DUPLICATE_KEYS: List<Shortcut> =
    listOf(ShortcutModifier.CONTROL, ShortcutModifier.COMMAND).map {
        Shortcut(key = ShortcutKey.D, modifiers = setOf(it))
    }

// The keys go to the editor once it is pressed: its focus is taken before the press reaches anything in it, and a
// key pressed on one of its bars' buttons reaches it too.
private fun Modifier.keyed(focus: FocusRequester, keys: ChartKeys): Modifier = this
    .focusRequester(focusRequester = focus)
    .focusable()
    .onKeyEvent { event ->
        event.type == KeyEventType.KeyDown && keys.pressed(event = event)
    }
    .pointerInput(Unit) {
        awaitEachGesture {
            awaitFirstDown(pass = PointerEventPass.Initial)
            focus.requestFocus()
        }
    }

// The color every chosen box has, or none when they differ.
private fun paintedOf(chart: Chart, boxes: Set<String>): String? = boxes
    .map { chart.nodeOf(id = it)?.color }
    .distinct()
    .singleOrNull()

// A shape dragged from the palette shows where it would go; let go over the canvas, it is added there.
private fun dragged(
    shape: ChartShape,
    editing: ChartEditing,
    size: Size,
    onEdit: (ChartEdit) -> Unit,
    at: Offset?
) {
    val last = editing.dropping

    editing.dropping = at?.let {
        shape to it
    }

    if (at != null || last == null) return
    val (_, where) = last
    val isInside = where.x in 0f..size.width && where.y in 0f..size.height

    val point = editing
        .view
        ?.canvasOf(screen = where)
        ?.takeIf { isInside } ?: return

    add(shape = shape, at = point, onEdit = onEdit)
}

private fun add(
    shape: ChartShape,
    at: app.notekea.charts.domain.ChartGeometry.Point,
    onEdit: (ChartEdit) -> Unit
) = onEdit(
    ChartEdit.Add(
        shape = shape,
        x = at.x.roundToInt(),
        y = at.y.roundToInt()
    )
)

@Preview
@Composable
private fun ChartEditorPreview() {
    NotekeaPreviewThemes {
        ChartEditor(
            chart = ChartSamples.ORDERS,
            actions = ChartEditorActions(onEdit = {}),
            description = "Orders"
        )
    }
}
