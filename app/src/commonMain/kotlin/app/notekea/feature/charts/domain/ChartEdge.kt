package app.notekea.feature.charts.domain

data class ChartEdge(
    val id: String,
    val from: String,
    val to: String,
    val label: String = "",
    val fromSide: String? = null,
    val toSide: String? = null,
    val kept: Map<String, String> = emptyMap()
)
