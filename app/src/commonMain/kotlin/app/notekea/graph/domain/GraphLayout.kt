package app.notekea.graph.domain

import app.notekea.core.notes.domain.RelativePath
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Where the graph's notes sit. Around a note they sit on [rings], one per link away. The whole vault
 * is [spread] by forces: edges pull, near notes push apart, within a grid, so each round stays linear in the notes.
 */
class GraphLayout {
    /** [depths] as rings around (0, 0), folders side by side, the same way every time. */
    fun rings(graph: NoteGraph, depths: Map<RelativePath, Int>): Map<RelativePath, GraphPoint> {
        val points = HashMap<RelativePath, GraphPoint>()

        // Each ring sits past the one inside it: a crowded inner ring measured alone would land outside a sparse
        // outer one, and the rings would cross.
        var previousRadius = 0f

        graph
            .nodes
            .groupBy {
                depths[it.path] ?: 0
            }.entries
            .sortedBy { it.key }
            .forEach { (depth, nodes) ->
                val ring = nodes.sortedWith(compareBy({ it.folder }, { it.name }))

                val radius = if (depth == 0) {
                    0f
                } else {
                    max(previousRadius + RING_GAP, ring.size * MIN_ARC / TURN)
                }

                previousRadius = radius

                ring.forEachIndexed { index, node ->
                    val angle = START_ANGLE + TURN * index / ring.size + depth * RING_TWIST

                    points[node.path] = if (depth == 0) {
                        ORIGIN
                    } else {
                        pointAt(angle, radius)
                    }
                }
            }

        return points
    }

    /** The whole [graph] after [rounds] of forces; [onRound] may stop it, a cancelled caller for one. */
    suspend fun spread(
        graph: NoteGraph,
        rounds: Int = ROUNDS,
        onRound: suspend () -> Unit = {}
    ): Map<RelativePath, GraphPoint> {
        val index = graph.nodes.withIndex().associate { (i, node) ->
            node.path to i
        }

        val x = FloatArray(graph.nodes.size) { spiral(it).x }

        val y = FloatArray(graph.nodes.size) { spiral(it).y }

        val pairs = graph.edges.mapNotNull { edge ->
            val first = index[edge.first]
            val second = index[edge.second]
            if (first == null || second == null) null else first to second
        }

        repeat(rounds) { round ->
            onRound()
            val pushX = FloatArray(x.size)
            val pushY = FloatArray(y.size)

            repel(x, y, pushX, pushY)

            attract(pairs, x, y, pushX, pushY)

            val heat = 1f - round.toFloat() / rounds

            for (i in x.indices) {
                x[i] += limited(
                    pushX[i] - x[i] * GRAVITY,
                    heat
                )

                y[i] += limited(
                    pushY[i] - y[i] * GRAVITY,
                    heat
                )
            }
        }

        return graph.nodes.indices.associate {
            graph.nodes[it].path to GraphPoint(
                x[it],
                y[it]
            )
        }
    }

    private fun repel(x: FloatArray, y: FloatArray, pushX: FloatArray, pushY: FloatArray) {
        val cells = HashMap<Long, MutableList<Int>>()

        for (i in x.indices) {
            cells.getOrPut(
                key = cellOf(
                    x[i],
                    y[i]
                )
            ) { mutableListOf() } += i
        }

        for (i in x.indices) {
            val column = (x[i] / CELL).toInt()
            val row = (y[i] / CELL).toInt()

            for (c in column - 1..column + 1) {
                for (r in row - 1..row + 1) {
                    cells[
                        keyOf(c, r)
                    ]?.forEach { other ->
                        if (other != i) {
                            push(i, other, x, y, pushX, pushY)
                        }
                    }
                }
            }
        }
    }

    private fun push(
        i: Int,
        other: Int,
        x: FloatArray,
        y: FloatArray,
        pushX: FloatArray,
        pushY: FloatArray
    ) {
        val dx = x[i] - x[other]
        val dy = y[i] - y[other]
        val distance = max(sqrt(dx * dx + dy * dy), MIN_DISTANCE)
        val force = REPULSION / (distance * distance)
        pushX[i] += dx * force
        pushY[i] += dy * force
    }

    private fun attract(
        pairs: List<Pair<Int, Int>>,
        x: FloatArray,
        y: FloatArray,
        pushX: FloatArray,
        pushY: FloatArray
    ) {
        pairs.forEach { (first, second) ->
            val dx = x[second] - x[first]
            val dy = y[second] - y[first]
            pushX[first] += dx * SPRING
            pushY[first] += dy * SPRING
            pushX[second] -= dx * SPRING
            pushY[second] -= dy * SPRING
        }
    }

    private fun limited(value: Float, heat: Float): Float = value.coerceIn(
        -MAX_STEP * heat,
        MAX_STEP * heat
    )

    private fun cellOf(x: Float, y: Float): Long = keyOf(
        (x / CELL).toInt(),
        (y / CELL).toInt()
    )

    private fun keyOf(
        column: Int,
        row: Int
    ): Long = (column.toLong() shl Int.SIZE_BITS) xor (row.toLong() and INT_MASK)

    // A sunflower spiral: an even start, and the same one every time.
    private fun spiral(index: Int): GraphPoint = pointAt(
        index * GOLDEN_ANGLE,
        SPIRAL_STEP * sqrt(index.toFloat())
    )

    private fun pointAt(angle: Float, radius: Float): GraphPoint = GraphPoint(
        cos(angle) * radius,
        sin(angle) * radius
    )

    private companion object {
        val ORIGIN = GraphPoint(0f, 0f)
        const val TURN = (2 * PI).toFloat()
        const val START_ANGLE = (-PI / 2).toFloat()
        const val RING_TWIST = 0.4f
        const val RING_GAP = 170f
        const val MIN_ARC = 110f
        const val ROUNDS = 80
        const val CELL = 150f
        const val MIN_DISTANCE = 1f
        const val REPULSION = 1_200f
        const val SPRING = 0.04f
        const val GRAVITY = 0.01f
        const val MAX_STEP = 30f
        const val SPIRAL_STEP = 30f
        const val GOLDEN_ANGLE = 2.3999631f
        const val INT_MASK = 0xFFFFFFFFL
    }
}
