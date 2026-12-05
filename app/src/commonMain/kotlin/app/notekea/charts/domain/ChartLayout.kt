package app.notekea.charts.domain

/**
 * A flowchart laid out by the code, as the chat writes one: its boxes in rows from the first, each row below the
 * boxes its arrows come from, and a box's shape from its words (a question is a decision; the first and last, ends).
 */
object ChartLayout {
    const val WIDTH = 200
    const val HEIGHT = 70
    private const val ROW_GAP = 60
    private const val COLUMN_GAP = 40

    /** The chart of the boxes named in [steps], in order, joined by [arrows]. */
    fun of(steps: List<String>, arrows: List<ChartArrow>): Chart {
        val trimmed = arrows.map { ChartArrow(it.from.trim(), it.to.trim(), it.label.trim()) }
        val ends = trimmed.flatMap { listOf(it.from, it.to) }
        val names = (steps.map { it.trim() } + ends).distinct()

        val nodes = rowsOf(names = names, arrows = trimmed).flatMapIndexed { row, boxes ->
            boxes.mapIndexed { column, name ->
                nodeOf(
                    name = name,
                    place = Place(row, column, boxes.size),
                    names = names,
                    arrows = trimmed
                )
            }
        }

        val edges = trimmed.mapIndexed { index, arrow ->
            ChartEdge(
                id = "e${index + 1}",
                from = idOf(name = arrow.from, names = names),
                to = idOf(name = arrow.to, names = names),
                label = arrow.label
            )
        }

        return Chart(nodes = nodes, edges = edges)
    }

    private fun nodeOf(
        name: String,
        place: Place,
        names: List<String>,
        arrows: List<ChartArrow>
    ): ChartNode {
        val step = WIDTH + COLUMN_GAP

        return ChartNode(
            id = idOf(name = name, names = names),
            text = name,
            x = place.column * step - (place.count - 1) * step / 2,
            y = place.row * (HEIGHT + ROW_GAP),
            width = WIDTH,
            height = HEIGHT,
            shape = shapeOf(name = name, names = names, arrows = arrows)
        )
    }

    // A box's row: one below the lowest box an arrow comes to it from, its first visit; a loop back does not move it.
    private fun rowsOf(names: List<String>, arrows: List<ChartArrow>): List<List<String>> {
        val rows = mutableMapOf<String, Int>()

        names.forEach { name ->
            val above = arrows
                .filter { it.to == name }
                .mapNotNull { arrow ->
                    rows[arrow.from]
                }
                .maxOrNull()

            rows[name] = above?.plus(1) ?: 0
        }

        val byRow = names.groupBy { rows.getValue(it) }
        return byRow.toSortedMap().values.toList()
    }

    private fun shapeOf(name: String, names: List<String>, arrows: List<ChartArrow>): ChartShape {
        val isLast = arrows.isNotEmpty() && arrows.none { it.from == name }
        val isEnd = name == names.first() || isLast

        return when {
            name.endsWith(suffix = "?") -> ChartShape.DIAMOND
            isEnd -> ChartShape.ROUNDED
            else -> ChartShape.BOX
        }
    }

    private fun idOf(name: String, names: List<String>): String = "n${names.indexOf(name) + 1}"

    private class Place(
        val row: Int,
        val column: Int,
        val count: Int
    )
}
