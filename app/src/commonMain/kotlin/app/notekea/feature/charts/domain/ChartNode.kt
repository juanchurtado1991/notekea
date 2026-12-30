package app.notekea.feature.charts.domain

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
    fun reshaped(shape: ChartShape): ChartNode = copy(
        shape = shape,
        kept = if (kind == ChartNodeKind.TEXT) kept - SHAPE else kept
    )

    companion object {
        const val SHAPE = "shape"
    }
}
