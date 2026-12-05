package app.notekea.charts.domain

/** A chart as an edit leaves it: ids are new and unique, an arrow joins two boxes once, and none points at nothing. */
object ChartEdits {
    fun of(chart: Chart, edit: ChartEdit): Chart = when (edit) {
        is ChartEdit.Add -> added(chart = chart, edit = edit)
        is ChartEdit.Move -> chart.changing(id = edit.id) { it.copy(x = edit.x, y = edit.y) }
        is ChartEdit.Write -> chart.changing(id = edit.id) { it.copy(text = edit.text) }
        is ChartEdit.Join -> joined(chart = chart, edit = edit)
        is ChartEdit.Remove -> removed(chart = chart, ids = edit.ids)
    }

    /** The id the next box or arrow of [chart] gets. */
    fun nextId(chart: Chart): String {
        val taken = chart.nodes.map { it.id } + chart.edges.map { it.id }
        var next = taken.size + 1
        while ("c$next" in taken) next++
        return "c$next"
    }

    private fun added(chart: Chart, edit: ChartEdit.Add): Chart {
        val width = ChartLayout.WIDTH
        val height = ChartLayout.HEIGHT

        val node = ChartNode(
            id = nextId(chart = chart),
            text = "",
            x = edit.x - width / 2,
            y = edit.y - height / 2,
            width = width,
            height = height,
            shape = edit.shape
        )

        return chart.copy(nodes = chart.nodes + node)
    }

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
        val edge = ChartEdge(id = nextId(chart = chart), from = edit.from, to = edit.to)
        return chart.copy(edges = chart.edges + edge)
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

    private fun Chart.changing(id: String, change: (ChartNode) -> ChartNode): Chart {
        val nodes = nodes.map { node ->
            if (node.id == id) change(node) else node
        }

        return copy(nodes = nodes)
    }
}
