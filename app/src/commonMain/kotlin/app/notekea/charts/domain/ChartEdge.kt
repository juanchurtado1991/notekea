package app.notekea.charts.domain

/**
 * An arrow of a chart from the node [from] to the node [to], with its [label]; the sides it leaves and reaches
 * ([fromSide], [toSide]) are kept when the file names them, and else drawn where the boxes face each other; what
 * else the file writes of it, as its color or its ends, is kept as it was ([kept], each member's JSON).
 */
data class ChartEdge(
    val id: String,
    val from: String,
    val to: String,
    val label: String = "",
    val fromSide: String? = null,
    val toSide: String? = null,
    val kept: Map<String, String> = emptyMap()
)
