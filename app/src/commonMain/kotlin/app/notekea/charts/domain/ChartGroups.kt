package app.notekea.charts.domain

/**
 * Ideas under headings with no arrow between them, laid out by the code as a grid of groups, two to a row, each of the
 * canvas's colours with a box per idea: a SWOT's four quadrants, the pros and cons of a choice (dogfood 2026-12-07).
 */
internal object ChartGroups {
    private const val COLUMNS = 2
    private const val GROUP_WIDTH = 380
    private const val GAP = 20
    private const val HEADER = 50
    private const val ITEM_HEIGHT = 60
    private const val ITEM_GAP = 15
    private const val PADDING = 20

    // Green, red, cyan, orange, yellow, purple: a SWOT's strengths, weaknesses, opportunities and threats in the
    // colours they are drawn in, as Obsidian numbers its six.
    private val COLORS = listOf("4", "1", "5", "2", "3", "6")

    /** The chart of [groups], each its heading and its ideas, in order. */
    fun of(groups: List<Group>): Chart {
        val heights = groups.map { heightOf(items = it.items.size) }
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
                    id = "n$item",
                    text = text,
                    x = x + PADDING,
                    y = y + HEADER + at * (ITEM_HEIGHT + ITEM_GAP),
                    width = GROUP_WIDTH - 2 * PADDING,
                    height = ITEM_HEIGHT,
                    shape = ChartShape.ROUNDED,
                    color = color
                )
            }

            listOf(groupOf(index, group, x, y, rowHeights[row], color)) + boxes
        }

        return Chart(nodes = nodes, edges = emptyList())
    }

    private fun groupOf(
        index: Int,
        group: Group,
        x: Int,
        y: Int,
        height: Int,
        color: String
    ) = ChartNode(
        id = "g${index + 1}",
        text = group.name,
        x = x,
        y = y,
        width = GROUP_WIDTH,
        height = height,
        kind = ChartNodeKind.GROUP,
        color = color
    )

    private fun heightOf(items: Int): Int = HEADER + items * (ITEM_HEIGHT + ITEM_GAP) + PADDING

    /** A heading of the chart's text and the ideas written under it. */
    data class Group(
        val name: String,
        val items: List<String>
    )
}
