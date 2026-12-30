package app.notekea.feature.charts.domain

internal object ChartGroups {
    private const val COLUMNS = 2
    private const val GROUP_WIDTH = 380
    private const val GAP = 20
    private const val HEADER = 50
    private const val ITEM_HEIGHT = 60
    private const val ITEM_GAP = 15
    private const val PADDING = 20

    private val COLORS = listOf("4", "1", "5", "2", "3", "6")

    fun of(groups: List<Group>): Chart {
        val heights = groups.map { heightOf(it.items.size) }
        val rowHeights = heights.chunked(size = COLUMNS).map { it.max() }
        var item = 0

        val nodes = groups.flatMapIndexed { index, group ->
            val row = index / COLUMNS
            val x = (index % COLUMNS) * (GROUP_WIDTH + GAP)

            val y = rowHeights.take(n = row).sumOf {
                it + GAP
            }

            val color = COLORS[index % COLORS.size]

            val boxes = group.items.mapIndexed { at, text ->
                item++

                ChartNode(
                    "n$item",
                    text,
                    x + PADDING,
                    y + HEADER + at * (ITEM_HEIGHT + ITEM_GAP),
                    GROUP_WIDTH - 2 * PADDING,
                    ITEM_HEIGHT,
                    ChartShape.ROUNDED,
                    color = color
                )
            }

            listOf(groupOf(index, group, x, y, rowHeights[row], color)) + boxes
        }

        return Chart(nodes, emptyList())
    }

    private fun groupOf(
        index: Int,
        group: Group,
        x: Int,
        y: Int,
        height: Int,
        color: String
    ) = ChartNode(
        "g${index + 1}",
        group.name,
        x,
        y,
        GROUP_WIDTH,
        height,
        kind = ChartNodeKind.GROUP,
        color = color
    )

    private fun heightOf(items: Int): Int = HEADER + items * (ITEM_HEIGHT + ITEM_GAP) + PADDING

    data class Group(val name: String, val items: List<String>)
}
