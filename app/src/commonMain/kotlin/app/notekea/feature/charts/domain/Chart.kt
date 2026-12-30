package app.notekea.feature.charts.domain

data class Chart(
    val nodes: List<ChartNode>,
    val edges: List<ChartEdge>,
    val kept: Map<String, String> = emptyMap()
) {
    fun nodeOf(id: String): ChartNode? = nodes.firstOrNull { it.id == id }

    companion object {
        val EMPTY = Chart(emptyList(), emptyList())
    }
}
