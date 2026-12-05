package app.notekea.charts.domain

/**
 * A box of a chart at [x], [y] of [width] by [height], in the canvas's units: its [text] (of a file or link node, the
 * file or the address; of a group, its label), its [shape], and its [kind] and [color] kept as the file has them.
 */
data class ChartNode(
    val id: String,
    val text: String,
    val x: Int,
    val y: Int,
    val width: Int,
    val height: Int,
    val shape: ChartShape = ChartShape.BOX,
    val kind: ChartNodeKind = ChartNodeKind.TEXT,
    val color: String? = null
)
