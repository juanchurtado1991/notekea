package app.notekea.graph.presentation.view

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animate
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.GraphPalette
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.motionTween
import app.notekea.graph.presentation.model.GraphDot
import app.notekea.graph.presentation.model.GraphIntent
import app.notekea.graph.presentation.model.GraphLine
import app.notekea.graph.presentation.model.GraphPreviewData
import app.notekea.graph.presentation.model.GraphScope
import app.notekea.graph.presentation.model.GraphState
import kotlin.math.max
import kotlin.math.min

private const val FIT_MARGIN = 0.42f
private const val MIN_ZOOM = 0.3f
private const val MAX_ZOOM = 4f
private const val ZOOM_STEP = 0.1f
private const val HIT_MARGIN = 8f
private const val PARALLAX_PER_DEPTH = 0.08f
private const val VAULT_LABEL_ZOOM = 1.6f
private const val MAX_SEMANTIC_DOTS = 120
private const val LABEL_BACKGROUND_ALPHA = 0.82f

/**
 * The map of the graph: drag to pan, scroll to zoom, a click selects and a double click opens. Hovering a note lights
 * up its neighbors. Notes farther from the center are smaller, fainter and move a little less, for a sense of depth,
 * and every change moves notes to their new places ([GraphMotion]), unless motion is reduced.
 */
@Composable
internal fun GraphCanvas(
    state: GraphState,
    onIntent: (GraphIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    var size by remember { mutableStateOf(IntSize.Zero) }

    var pan by remember { mutableStateOf(Offset.Zero) }

    var zoom by remember { mutableFloatStateOf(1f) }

    var hovered by remember { mutableStateOf<RelativePath?>(null) }

    val scale = rememberFit(
        target = fitOf(state, size)
    ) * zoom

    val motion = rememberMotion(state)

    val places = placesOf(state.dots, motion, size, pan, scale)

    val current by rememberUpdatedState(places)
    val dots by rememberUpdatedState(state.dots)
    val currentScale by rememberUpdatedState(scale)

    RevealNote(
        state.reveals,
        { pan },
        { zoom }
    ) { newPan, newZoom ->
        pan = newPan
        zoom = newZoom
    }

    val hit = { at: Offset ->
        noteAt(at, dots, current, currentScale)
    }

    Box(
        modifier
            .onSizeChanged { size = it }
            // Zoomed in or dragged, the notes stay in the map's area, never over the tabs and the bar around it.
            .clipToBounds()
            .mapGestures(
                hit,
                onIntent,
                { pan += it },
                { zoom = zoomedBy(zoom, it) },
                { hovered = it }
            )
    ) {
        Map(
            state,
            motion,
            places,
            scale,
            zoom,
            hovered
        )

        if (state.dots.size <= MAX_SEMANTIC_DOTS) NoteTargets(state, places, scale, onIntent)
    }
}

/** Drag to pan, scroll to zoom, a click selects, a double click opens, and hovering says which note is under. */
private fun Modifier.mapGestures(
    hit: (Offset) -> RelativePath?,
    onIntent: (GraphIntent) -> Unit,
    onPan: (Offset) -> Unit,
    onScroll: (Float) -> Unit,
    onHover: (RelativePath?) -> Unit
): Modifier = pointerInput(onIntent) {
    detectTapGestures(
        onTap = { at ->
            hit(at)?.let { onIntent(GraphIntent.OnNoteSelect(it)) }
        },
        onDoubleTap = { at ->
            hit(at)?.let { onIntent(GraphIntent.OnNoteOpen(it)) }
        }
    )
}.pointerInput(Unit) {
    detectDragGestures { _, drag -> onPan(drag) }
}.pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent()
            val change = event.changes.first()
            if (event.type == PointerEventType.Move) onHover(hit(change.position))
            if (event.type == PointerEventType.Exit) onHover(null)
            if (event.type == PointerEventType.Scroll) onScroll(change.scrollDelta.y)
        }
    }
}

private fun zoomedBy(
    zoom: Float,
    scroll: Float
): Float = (zoom * (1f - scroll * ZOOM_STEP)).coerceIn(
    MIN_ZOOM,
    MAX_ZOOM
)

/** Moving to a note found by search also takes the map back to the middle, at its usual zoom. */
@Composable
private fun RevealNote(
    reveals: Int,
    pan: () -> Offset,
    zoom: () -> Float,
    onMove: (Offset, Float) -> Unit
) {
    val spec = motionTween<Float>(NotekeaDimensions.MOTION_LONGEST_MILLIS)

    LaunchedEffect(reveals) {
        if (reveals == 0) return@LaunchedEffect
        val startPan = pan()
        val startZoom = zoom()

        animate(0f, 1f, animationSpec = spec) { value, _ ->
            onMove(
                lerp(startPan, Offset.Zero, value),
                lerp(startZoom, 1f, value)
            )
        }
    }
}

/** The scale that fits the notes, moving to a new one, except from the first, when the map had no size yet. */
@Composable
private fun rememberFit(target: Float): Float {
    val fit = remember { Animatable(target) }

    val spec = motionTween<Float>(NotekeaDimensions.MOTION_LONGEST_MILLIS)

    LaunchedEffect(target) {
        if (fit.value == 0f) {
            fit.snapTo(target)
        } else {
            fit.animateTo(target, spec)
        }
    }

    return fit.value
}

/** The move that goes on now, a new one each time the notes change. */
@Composable
private fun rememberMotion(state: GraphState): GraphMotion {
    var last by remember { mutableStateOf<GraphMotion?>(null) }

    val motion = remember(state.dots) {
        GraphMotion.after(state.dots, last, state.center)
    }

    val spec = motionTween<Float>(NotekeaDimensions.MOTION_LONGEST_MILLIS)

    SideEffect { last = motion }

    LaunchedEffect(motion) { motion.progress.animateTo(1f, spec) }

    return motion
}

/** Where each note is drawn now, those leaving too. */
private fun placesOf(
    dots: List<GraphDot>,
    motion: GraphMotion,
    size: IntSize,
    pan: Offset,
    scale: Float
): Map<RelativePath, Offset> {
    val middle = Offset(
        size.width / 2f,
        size.height / 2f
    )

    return (dots + motion.leaving).associate { dot ->
        dot.path to
            middle + motion.placeOf(dot = dot) * scale + pan * (1f - dot.depth * PARALLAX_PER_DEPTH)
    }
}

/** The scale that fits every note in [size], never above their own size. */
private fun fitOf(state: GraphState, size: IntSize): Float {
    val reach = state.dots.maxOfOrNull { max(kotlin.math.abs(it.x), kotlin.math.abs(it.y)) } ?: 1f
    val scaleToFit = if (reach <= 0f) 1f else min(size.width, size.height) * FIT_MARGIN / reach
    return min(scaleToFit, 1f)
}

/** The note under [point]: the dot drawn on top of the others there, as [drawOrderOf] paints them. */
internal fun noteAt(
    point: Offset,
    dots: List<GraphDot>,
    places: Map<RelativePath, Offset>,
    scale: Float
): RelativePath? = drawOrderOf(dots = dots)
    .lastOrNull { dot ->
        val place = places[dot.path]
        place != null && (place - point).getDistance() <= dot.radius * scale + HIT_MARGIN
    }?.path

@Composable
private fun Map(
    state: GraphState,
    motion: GraphMotion,
    places: Map<RelativePath, Offset>,
    scale: Float,
    zoom: Float,
    hovered: RelativePath?
) {
    val colors = MaterialTheme.colorScheme
    val measurer = rememberTextMeasurer(MAX_SEMANTIC_DOTS)

    val labelStyle = MaterialTheme.typography.labelMedium.copy(colors.onSurface)

    val paint = GraphPaint(
        places,
        scale,
        hovered?.let { neighborhoodOf(it, state.lines) }.orEmpty(),
        selected = state.selected,
        matches = remember(state.matches, state.query) {
            state.matches.toSet().takeIf { state.query.isNotBlank() }
        },
        showsAllLabels = state.scope == GraphScope.THIS_NOTE || zoom >= VAULT_LABEL_ZOOM,
        lineColor = colors.outline,
        accent = colors.primary,
        labelStyle = labelStyle,
        labelBackground = colors.surface.copy(LABEL_BACKGROUND_ALPHA),
        colorOf = { dot ->
            folderColor(
                dot.folder,
                state.folders,
                colors.onSurfaceVariant
            )
        }
    )

    Canvas(Modifier.fillMaxSize()) {
        drawDots(motion.leaving, paint, measurer, motion.fade)

        drawLines(state.lines, paint)

        drawDots(
            drawOrderOf(state.dots),
            paint,
            measurer,
            1f
        )
    }
}

/** The dots from the farthest to the center, the order they are drawn in, so the center ends on top. */
private fun drawOrderOf(dots: List<GraphDot>): List<GraphDot> = dots.sortedByDescending { it.depth }

/** The color of [folder] in the graph and its legend. */
internal fun folderColor(folder: String, folders: List<String>, root: Color): Color = folders
    .indexOf(element = folder)
    .takeIf { it >= 0 }
    ?.let { GraphPalette.colorAt(it) } ?: root

private fun neighborhoodOf(path: RelativePath, lines: List<GraphLine>): Set<RelativePath> = lines
    .filter {
        it.first == path || it.second == path
    }.flatMapTo(hashSetOf(path)) { listOf(it.first, it.second) }

/** What a screen reader finds on the map, one target per note, in place: a canvas has no elements of its own. */
@Composable
private fun NoteTargets(
    state: GraphState,
    places: Map<RelativePath, Offset>,
    scale: Float,
    onIntent: (GraphIntent) -> Unit
) {
    val density = LocalDensity.current

    state.dots.forEach { dot ->
        val place = places[dot.path] ?: return@forEach
        val radius = dot.radius * scale

        val side = with(density) { (radius * 2).toDp() }

        Box(
            Modifier
                .offset {
                    IntOffset(
                        (place.x - radius).toInt(),
                        (place.y - radius).toInt()
                    )
                }.size(size = side)
                .semantics {
                    contentDescription = dot.name
                    role = Role.Button
                    selected = dot.path == state.selected

                    onClick {
                        onIntent(GraphIntent.OnNoteSelect(dot.path))
                        true
                    }
                }
        )
    }
}

@Preview
@Composable
private fun GraphCanvasPreview() {
    NotekeaPreviewThemes {
        Box(Modifier.size(PREVIEW_SIZE_DP.dp)) {
            GraphCanvas(
                GraphPreviewData.state,
                {},
                Modifier.fillMaxSize()
            )
        }
    }
}

private const val PREVIEW_SIZE_DP = 420
