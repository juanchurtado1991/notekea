package app.notekea.charts.domain

/**
 * A box of a chart at [x], [y] of [width] by [height], in the canvas's units: its [text] (of a file or link node, the
 * file or the address; of a group, its label), its [shape], and its [kind], [color] and what else the file writes of
 * it ([kept], each member's JSON: a subpath, a background, a kind this app does not know) as the file has them.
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
    val color: String? = null,
    val kept: Map<String, String> = emptyMap()
) {
    /** Drawn as [shape], in place of one another app gave it. */
    fun reshaped(shape: ChartShape): ChartNode = copy(
        shape = shape,
        kept = if (kind == ChartNodeKind.TEXT) kept - SHAPE else kept
    )

    companion object {
        /** The member a file writes a box's shape in. */
        const val SHAPE = "shape"
    }
}
