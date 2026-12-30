package app.notekea.feature.graph.presentation.viewmodel

import app.notekea.core.common.Point
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.match.FuzzyMatcher
import app.notekea.feature.graph.domain.GraphEdge
import app.notekea.feature.graph.domain.GraphNode
import app.notekea.feature.graph.domain.NoteGraph
import app.notekea.feature.graph.presentation.model.GraphDirection
import app.notekea.feature.graph.presentation.model.GraphDot
import kotlin.math.abs
import kotlin.math.sqrt

private const val BASE_RADIUS = 9f
private const val RADIUS_PER_LINK = 3f
private const val MAX_RADIUS = 26f
private const val CENTER_RADIUS = 18f
private const val DEPTH_SHRINK = 0.12f
private const val SIDE_WEIGHT = 2f

internal fun dotsOf(
    graph: NoteGraph,
    points: Map<RelativePath, Point>,
    depths: Map<RelativePath, Int>
): List<GraphDot> = graph.nodes.mapNotNull { node ->
    points[node.path]?.let { point ->
        val depth = depths[node.path] ?: 0
        val isCenter = depths.isNotEmpty() && depth == 0
        val radius = radiusOf(node = node) * (1f - depth * DEPTH_SHRINK)

        val shownRadius = if (isCenter) maxOf(radius, CENTER_RADIUS) else radius

        GraphDot(
            node.path,
            node.name,
            node.folder,
            point.x,
            point.y,
            shownRadius,
            depth
        )
    }
}

private fun radiusOf(node: GraphNode): Float = (
    BASE_RADIUS + sqrt(node.links.toFloat()) * RADIUS_PER_LINK
).coerceAtMost(MAX_RADIUS)

internal fun matchesOf(
    query: String,
    paths: Collection<RelativePath>,
    matcher: FuzzyMatcher
): List<RelativePath> = if (query.isBlank()) {
    emptyList()
} else {
    paths
        .mapNotNull { path ->
            matcher.match(query, path.nameWithoutExtension)?.let {
                path to it.score
            }
        }.sortedWith(
            compareByDescending<Pair<RelativePath, Int>> { it.second }.thenBy { it.first.value }
        ).map { it.first }
}

internal fun noteTowards(
    direction: GraphDirection,
    selected: RelativePath,
    dots: List<GraphDot>,
    lines: List<GraphEdge>
): RelativePath? {
    val from = dots.firstOrNull { it.path == selected } ?: return null

    val joined = lines.mapNotNull { it.other(selected) }.toSet()

    return dots
        .filter {
            it.path in joined
        }.map { dot ->
            dot to scoreOf(
                direction,
                dot.x - from.x,
                dot.y - from.y
            )
        }.filter { (_, score) -> score != null }
        .minByOrNull { (_, score) ->
            score ?: Float.MAX_VALUE
        }?.first
        ?.path
}

internal fun connectedTo(
    path: RelativePath,
    lines: List<GraphEdge>
): List<RelativePath> = lines.filter { !it.isRelated }.mapNotNull { it.other(path) }

// Lower is better; null when the note lies the other way.
private fun scoreOf(direction: GraphDirection, dx: Float, dy: Float): Float? {
    val ahead = dx * direction.dx + dy * direction.dy
    if (ahead <= 0f) return null
    val side = abs(dx * direction.dy) + abs(dy * direction.dx)
    return ahead + side * SIDE_WEIGHT
}
