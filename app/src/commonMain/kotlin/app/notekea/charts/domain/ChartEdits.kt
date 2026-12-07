package app.notekea.charts.domain

import kotlin.math.roundToInt

/**
 * A chart as an edit leaves it: boxes on a grid of [GRID], ids new and unique, an arrow joining two boxes once, and
 * none pointing at nothing.
 */
object ChartEdits {
    const val GRID = 10
    const val MIN_WIDTH = 40
    const val MIN_HEIGHT = 30

    fun of(chart: Chart, edit: ChartEdit): Chart = when (edit) {
        is ChartEdit.Add -> {
            added(chart = chart, edit = edit)
        }

        is ChartEdit.Move -> {
            chart.changing(ids = setOf(edit.id)) { it.copy(x = snap(edit.x), y = snap(edit.y)) }
        }

        is ChartEdit.MoveAll -> {
            edit.moves.fold(initial = chart) { moved, move -> of(chart = moved, edit = move) }
        }

        is ChartEdit.Write -> {
            chart.changing(ids = setOf(edit.id)) { it.copy(text = edit.text) }
        }

        is ChartEdit.Join -> {
            joined(chart = chart, edit = edit)
        }

        is ChartEdit.Remove -> {
            removed(chart = chart, ids = edit.ids)
        }

        is ChartEdit.Resize -> {
            chart.changing(ids = setOf(edit.id)) { resized(node = it, edit = edit) }
        }

        is ChartEdit.Paint -> {
            chart.changing(ids = edit.ids) { it.copy(color = edit.color) }
        }

        is ChartEdit.Reshape -> {
            chart.changing(ids = edit.ids) { it.copy(shape = edit.shape) }
        }

        is ChartEdit.Label -> {
            labelled(chart = chart, edit = edit)
        }

        is ChartEdit.Paste -> {
            pasted(chart = chart, edit = edit)
        }
    }

    /** The id the next box or arrow of [chart] gets. */
    fun nextId(chart: Chart): String = idsAfter(chart = chart).first()

    /** A coordinate on the grid. */
    fun snap(value: Int): Int = (value.toFloat() / GRID).roundToInt() * GRID

    private fun added(chart: Chart, edit: ChartEdit.Add): Chart {
        val width = ChartLayout.WIDTH
        val height = ChartLayout.HEIGHT

        val node = ChartNode(
            id = nextId(chart = chart),
            text = "",
            x = snap(edit.x - width / 2),
            y = snap(edit.y - height / 2),
            width = width,
            height = height,
            shape = edit.shape
        )

        return chart.copy(nodes = chart.nodes + node)
    }

    private fun resized(node: ChartNode, edit: ChartEdit.Resize): ChartNode = node.copy(
        width = snap(edit.width).coerceAtLeast(minimumValue = MIN_WIDTH),
        height = snap(edit.height).coerceAtLeast(minimumValue = MIN_HEIGHT)
    )

    private fun joined(chart: Chart, edit: ChartEdit.Join): Chart {
        val isKnown = chart.nodeOf(id = edit.from) != null && chart.nodeOf(id = edit.to) != null

        val isThere = chart.edges.any { edge ->
            edge.from == edit.from && edge.to == edit.to
        }

        val isNew =
            isKnown &&
                !isThere &&
                edit.from != edit.to

        if (!isNew) return chart

        val edge = ChartEdge(
            id = nextId(chart = chart),
            from = edit.from,
            to = edit.to,
            fromSide = edit.fromSide?.written,
            toSide = edit.toSide?.written
        )

        return chart.copy(edges = chart.edges + edge)
    }

    private fun labelled(chart: Chart, edit: ChartEdit.Label): Chart {
        val edges = chart.edges.map { edge ->
            if (edge.id == edit.id) edge.copy(label = edit.text) else edge
        }

        return chart.copy(edges = edges)
    }

    // The copies' ids follow the chart's; an arrow is copied only when both its boxes are.
    private fun pasted(chart: Chart, edit: ChartEdit.Paste): Chart {
        val ids = idsAfter(chart = chart).iterator()

        val renamed = edit.nodes.associate {
            it.id to ids.next()
        }

        val nodes = edit.nodes.map { node ->
            node.copy(
                id = renamed.getValue(node.id),
                x = node.x + edit.dx,
                y = node.y + edit.dy
            )
        }

        val edges = edit.edges.mapNotNull { edge ->
            val from = renamed[edge.from] ?: return@mapNotNull null
            val to = renamed[edge.to] ?: return@mapNotNull null

            edge.copy(
                id = ids.next(),
                from = from,
                to = to
            )
        }

        return Chart(
            nodes = chart.nodes + nodes,
            edges = chart.edges + edges
        )
    }

    // A box's arrows go with it.
    private fun removed(chart: Chart, ids: Set<String>): Chart {
        val nodes = chart.nodes.filterNot { node ->
            node.id in ids
        }

        val kept = nodes.map { it.id }.toSet()

        val edges = chart.edges.filter { edge ->
            edge.id !in ids &&
                edge.from in kept &&
                edge.to in kept
        }

        return Chart(nodes = nodes, edges = edges)
    }

    private fun idsAfter(chart: Chart): Sequence<String> {
        val taken = chart.nodes.map { it.id } + chart.edges.map { it.id }

        return generateSequence(seed = taken.size + 1) {
            it + 1
        }.map { "c$it" }.filter {
            it !in taken
        }
    }

    private fun Chart.changing(ids: Set<String>, change: (ChartNode) -> ChartNode): Chart {
        val nodes = nodes.map { node ->
            if (node.id in ids) change(node) else node
        }

        return copy(nodes = nodes)
    }
}
